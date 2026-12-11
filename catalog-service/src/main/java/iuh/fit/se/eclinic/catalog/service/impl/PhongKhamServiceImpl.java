package iuh.fit.se.eclinic.catalog.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.catalog.dto.request.PhongKhamRequest;
import iuh.fit.se.eclinic.catalog.dto.response.PhongKhamLuaChonResponse;
import iuh.fit.se.eclinic.catalog.dto.response.PhongKhamQuanTriResponse;
import iuh.fit.se.eclinic.catalog.dto.response.PhongKhamResponse;
import iuh.fit.se.eclinic.catalog.repository.ChuyenKhoaRepository;
import iuh.fit.se.eclinic.catalog.repository.LichLamViecChiDocRepository;
import iuh.fit.se.eclinic.catalog.repository.LichLamViecChiDocRepository.SoCaTheoPhong;
import iuh.fit.se.eclinic.catalog.repository.PhongKhamRepository;
import iuh.fit.se.eclinic.catalog.service.PhongKhamService;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.entity.catalog.ChuyenKhoa;
import iuh.fit.se.eclinic.common.entity.catalog.PhongKham;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.enums.TrangThaiPhongKham;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.util.MauTimKiem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PhongKhamServiceImpl implements PhongKhamService {

    private final PhongKhamRepository phongKhamRepository;
    private final ChuyenKhoaRepository chuyenKhoaRepository;
    private final LichLamViecChiDocRepository lichLamViecChiDocRepository;

    @Override
    public PhongKham layTheoId(Long id) {
        return phongKhamRepository.findById(id).orElseThrow(() -> new LoiKhongTimThay("PhongKham", id));
    }

    @Override
    public List<PhongKham> layDangHoatDong() {
        return phongKhamRepository.findByTrangThaiOrderByTenPhongAsc(TrangThaiPhongKham.HOAT_DONG);
    }

    @Override
    public List<PhongKham> layDangHoatDongTheoChuyenKhoa(Long chuyenKhoaId) {
        return phongKhamRepository.findByChuyenKhoaIdAndTrangThaiOrderByTenPhongAsc(chuyenKhoaId,
                TrangThaiPhongKham.HOAT_DONG);
    }

    @Override
    public List<PhongKhamResponse> danhSachDangHoatDong(Long idChuyenKhoa) {
        // Trong transaction chỉ đọc của class: tên chuyên khoa (quan hệ lazy) được tải tại đây
        NgonNgu ngonNgu = NgonNgu.hienTai();
        return (idChuyenKhoa == null ? layDangHoatDong() : layDangHoatDongTheoChuyenKhoa(idChuyenKhoa)).stream()
                .map(phong -> new PhongKhamResponse(phong.getId(), phong.ten(ngonNgu), phong.tang(ngonNgu),
                        phong.getChuyenKhoa().getId(), phong.getChuyenKhoa().ten(ngonNgu)))
                .toList();
    }

    @Override
    public List<PhongKhamLuaChonResponse> luaChonQuanTri() {
        NgonNgu ngonNgu = NgonNgu.hienTai();
        return phongKhamRepository.findAllByOrderByTenPhongAscIdAsc().stream()
                .map(phong -> new PhongKhamLuaChonResponse(phong.getId(), phong.ten(ngonNgu), phong.tang(ngonNgu),
                        phong.getChuyenKhoa().getId(), phong.getChuyenKhoa().ten(ngonNgu), phong.getTrangThai()))
                .toList();
    }

    @Override
    public TrangDuLieu<PhongKhamQuanTriResponse> danhSach(String tuKhoa, Long idChuyenKhoa,
            TrangThaiPhongKham trangThai, int trang, int kichThuoc) {
        Page<PhongKham> ketQua = phongKhamRepository.timChoQuanTri(MauTimKiem.chua(tuKhoa), idChuyenKhoa, trangThai,
                PageRequest.of(trang, kichThuoc));
        List<Long> idCacPhong = ketQua.getContent().stream().map(PhongKham::getId).toList();
        LocalDateTime bayGio = LocalDateTime.now();
        Map<Long, Long> soCa = idCacPhong.isEmpty() ? Map.of()
                : lichLamViecChiDocRepository
                        .demCaSapToiTheoPhong(idCacPhong, bayGio.toLocalDate(), bayGio.toLocalTime()).stream()
                        .collect(Collectors.toMap(SoCaTheoPhong::getIdPhongKham, SoCaTheoPhong::getSoCa));
        return TrangDuLieu.tu(ketQua.map(phong -> toResponse(phong, soCa.getOrDefault(phong.getId(), 0L))));
    }

    @Override
    @Transactional
    public PhongKhamQuanTriResponse them(PhongKhamRequest request) {
        String tenPhong = request.tenPhong().trim();
        ChuyenKhoa chuyenKhoa = timChuyenKhoa(request.idChuyenKhoa());
        String tenPhongEn = rongThanhNull(request.tenPhongEn());
        if (phongKhamRepository.existsByTenPhong(tenPhong)) {
            throw new LoiNghiepVu(MaLoi.TEN_PHONG_DA_TON_TAI);
        }
        if (tenPhongEn != null && phongKhamRepository.existsByTenPhongEn(tenPhongEn)) {
            throw new LoiNghiepVu(MaLoi.TEN_PHONG_DA_TON_TAI, "loi.TEN_PHONG_DA_TON_TAI.tiengAnh");
        }
        PhongKham phong = new PhongKham();
        phong.setTenPhong(tenPhong);
        phong.setTenPhongEn(tenPhongEn);
        phong.setTang(rongThanhNull(request.tang()));
        phong.setTangEn(rongThanhNull(request.tangEn()));
        phong.setChuyenKhoa(chuyenKhoa);
        phong.setTrangThai(TrangThaiPhongKham.HOAT_DONG);
        phongKhamRepository.saveAndFlush(phong);
        log.info("Thêm phòng khám id={} ({})", phong.getId(), tenPhong);
        return toResponse(phong, 0);
    }

    @Override
    @Transactional
    public PhongKhamQuanTriResponse sua(Long id, PhongKhamRequest request) {
        // Khoá dòng phòng khám trước mọi câu đọc khác
        PhongKham phong = khoa(id);
        long soCaSapToi = demCaSapToi(id);
        String tenPhong = request.tenPhong().trim();
        // Kiểm tra trước khi sửa entity đang được quản lý
        String tenPhongEn = rongThanhNull(request.tenPhongEn());
        if (phongKhamRepository.existsByTenPhongAndIdNot(tenPhong, id)) {
            throw new LoiNghiepVu(MaLoi.TEN_PHONG_DA_TON_TAI);
        }
        if (tenPhongEn != null && phongKhamRepository.existsByTenPhongEnAndIdNot(tenPhongEn, id)) {
            throw new LoiNghiepVu(MaLoi.TEN_PHONG_DA_TON_TAI, "loi.TEN_PHONG_DA_TON_TAI.tiengAnh");
        }
        if (!phong.getChuyenKhoa().getId().equals(request.idChuyenKhoa())) {
            ChuyenKhoa chuyenKhoaMoi = timChuyenKhoa(request.idChuyenKhoa());
            if (soCaSapToi > 0) {
                throw new LoiNghiepVu(MaLoi.PHONG_CON_CA_LAM_VIEC, "loi.PHONG_CON_CA_LAM_VIEC.doiChuyenKhoa", String.valueOf(soCaSapToi));
            }
            phong.setChuyenKhoa(chuyenKhoaMoi);
        }
        phong.setTenPhong(tenPhong);
        phong.setTenPhongEn(tenPhongEn);
        phong.setTang(rongThanhNull(request.tang()));
        phong.setTangEn(rongThanhNull(request.tangEn()));
        phongKhamRepository.saveAndFlush(phong);
        log.info("Sửa phòng khám id={}", id);
        return toResponse(phong, soCaSapToi);
    }

    @Override
    @Transactional
    public PhongKhamQuanTriResponse ngungHoatDong(Long id) {
        PhongKham phong = khoa(id);
        long soCaSapToi = demCaSapToi(id);
        if (phong.getTrangThai() == TrangThaiPhongKham.NGUNG_HOAT_DONG) {
            return toResponse(phong, soCaSapToi);
        }
        if (soCaSapToi > 0) {
            throw new LoiNghiepVu(MaLoi.PHONG_CON_CA_LAM_VIEC, "loi.PHONG_CON_CA_LAM_VIEC.ngungHoatDong", String.valueOf(soCaSapToi));
        }
        phong.setTrangThai(TrangThaiPhongKham.NGUNG_HOAT_DONG);
        log.info("Phòng khám id={} ngừng hoạt động", id);
        return toResponse(phong, 0);
    }

    @Override
    @Transactional
    public PhongKhamQuanTriResponse hoatDongLai(Long id) {
        PhongKham phong = khoa(id);
        long soCaSapToi = demCaSapToi(id);
        if (phong.getTrangThai() != TrangThaiPhongKham.HOAT_DONG) {
            phong.setTrangThai(TrangThaiPhongKham.HOAT_DONG);
            log.info("Phòng khám id={} hoạt động lại", id);
        }
        return toResponse(phong, soCaSapToi);
    }

    /** booking-service khoá cùng dòng này khi tạo ca, nên có khoá rồi thì không ca nào đang xếp dở vào phòng. */
    private PhongKham khoa(Long id) {
        return phongKhamRepository.findByIdForUpdate(id).orElseThrow(() -> new LoiKhongTimThay("PhongKham", id));
    }

    private long demCaSapToi(Long idPhongKham) {
        LocalDateTime bayGio = LocalDateTime.now();
        return lichLamViecChiDocRepository.demCaSapToiCuaPhong(idPhongKham, bayGio.toLocalDate(),
                bayGio.toLocalTime());
    }

    private ChuyenKhoa timChuyenKhoa(Long id) {
        return chuyenKhoaRepository.findById(id).orElseThrow(() -> new LoiKhongTimThay("ChuyenKhoa", id));
    }

    private static PhongKhamQuanTriResponse toResponse(PhongKham phong, long soCaSapToi) {
        return new PhongKhamQuanTriResponse(phong.getId(), phong.getTenPhong(), phong.getTenPhongEn(), phong.getTang(),
                phong.getTangEn(), phong.getChuyenKhoa().getId(), phong.getChuyenKhoa().ten(NgonNgu.hienTai()),
                phong.getTrangThai(), soCaSapToi);
    }

    private static String rongThanhNull(String chuoi) {
        return chuoi == null || chuoi.isBlank() ? null : chuoi.trim();
    }

}
