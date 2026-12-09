package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.request.TheoDoiDanhGiaRequest;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichSuDanhGiaResponse;
import iuh.fit.se.eclinic.booking.mapper.DanhGiaMapper;
import iuh.fit.se.eclinic.booking.repository.DanhGiaRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.LichSuDanhGiaRepository;
import iuh.fit.se.eclinic.booking.repository.QuanTriVienChiDocRepository;
import iuh.fit.se.eclinic.booking.service.KiemDuyetDanhGiaService;
import iuh.fit.se.eclinic.common.entity.booking.DanhGia;
import iuh.fit.se.eclinic.common.entity.booking.LichSuDanhGia;
import iuh.fit.se.eclinic.common.entity.identity.QuanTriVien;
import iuh.fit.se.eclinic.common.enums.HanhDongDanhGia;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class KiemDuyetDanhGiaServiceImpl implements KiemDuyetDanhGiaService {

    private final DanhGiaRepository danhGiaRepository;
    private final LichSuDanhGiaRepository lichSuDanhGiaRepository;
    private final LichHenRepository lichHenRepository;
    private final QuanTriVienChiDocRepository quanTriVienChiDocRepository;
    private final DanhGiaMapper danhGiaMapper;

    @Override
    public DanhGiaQuanTriResponse an(Long idTaiKhoanQuanTri, Long id, String lyDo) {
        layDanhGia(id);
        QuanTriVien quanTri = layQuanTri(idTaiKhoanQuanTri);
        String lyDoGon = lyDo.trim();
        // Chỉ ẩn đánh giá đang hiển thị: 2 quản trị viên ẩn cùng lúc thì người sau không ghi được dòng nào
        if (danhGiaRepository.an(id, lyDoGon, quanTri.getId(), LocalDateTime.now()) == 0) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_DA_THAY_DOI, "loi.DU_LIEU_DA_THAY_DOI.danhGiaDaAn");
        }
        ghiLichSu(id, HanhDongDanhGia.AN, lyDoGon, quanTri, null, null);
        log.info("Quản trị viên id={} ẩn đánh giá của lịch hẹn id={}", quanTri.getId(), id);
        return docLai(id);
    }

    @Override
    public DanhGiaQuanTriResponse hienLai(Long idTaiKhoanQuanTri, Long id, String lyDo) {
        layDanhGia(id);
        QuanTriVien quanTri = layQuanTri(idTaiKhoanQuanTri);
        String lyDoGon = lyDo.trim();
        if (danhGiaRepository.hienLai(id) == 0) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_DA_THAY_DOI, "loi.DU_LIEU_DA_THAY_DOI.danhGiaDaHien");
        }
        ghiLichSu(id, HanhDongDanhGia.HIEN_LAI, lyDoGon, quanTri, null, null);
        log.info("Quản trị viên id={} hiện lại đánh giá của lịch hẹn id={}", quanTri.getId(), id);
        return docLai(id);
    }

    @Override
    public DanhGiaQuanTriResponse capNhatTheoDoi(Long idTaiKhoanQuanTri, Long id, TheoDoiDanhGiaRequest request) {
        DanhGia danhGia = layDanhGia(id);
        if (danhGia.getSoSao() > DanhGiaMapper.SO_SAO_THEO_DOI) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.theoDoiDanhGia");
        }
        TrangThaiTheoDoiDanhGia truoc = DanhGiaMapper.trangThaiTheoDoi(danhGia);
        String ghiChu = rongThanhNull(request.ghiChu());
        if (truoc == request.trangThai() && Objects.equals(ghiChu, danhGia.getGhiChuNoiBo())) {
            return danhGiaMapper.toQuanTri(danhGia);
        }
        QuanTriVien quanTri = layQuanTri(idTaiKhoanQuanTri);
        // Số sao có thể vừa được bệnh nhân sửa lên trên 2 sao
        if (danhGiaRepository.capNhatTheoDoi(id, request.trangThai().name(), ghiChu, quanTri.getId(),
                LocalDateTime.now()) == 0) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_DA_THAY_DOI);
        }
        ghiLichSu(id, HanhDongDanhGia.THEO_DOI, ghiChu, quanTri, truoc.name(), request.trangThai().name());
        log.info("Quản trị viên id={} cập nhật theo dõi đánh giá của lịch hẹn id={}: {} -> {}", quanTri.getId(), id,
                truoc, request.trangThai());
        return docLai(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LichSuDanhGiaResponse> lichSu(Long id) {
        layDanhGia(id);
        return lichSuDanhGiaRepository.timTheoLichHen(id).stream().map(danhGiaMapper::toLichSu).toList();
    }

    private DanhGia layDanhGia(Long id) {
        return danhGiaRepository.findByLichHenId(id)
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.danhGia"));
    }

    private QuanTriVien layQuanTri(Long idTaiKhoanQuanTri) {
        return quanTriVienChiDocRepository.findByTaiKhoanId(idTaiKhoanQuanTri)
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_CO_QUYEN));
    }

    /** Lịch hẹn lấy bằng tham chiếu: persistence context đã bị xoá sau câu UPDATE. */
    private void ghiLichSu(Long id, HanhDongDanhGia hanhDong, String lyDo, QuanTriVien quanTri, String truoc,
            String sau) {
        LichSuDanhGia dong = new LichSuDanhGia();
        dong.setLichHen(lichHenRepository.getReferenceById(id));
        dong.setHanhDong(hanhDong);
        dong.setLyDo(lyDo);
        dong.setQuanTri(quanTri);
        dong.setGiaTriTruoc(truoc);
        dong.setGiaTriSau(sau);
        lichSuDanhGiaRepository.save(dong);
    }

    /** Đánh giá vừa ghi bằng câu UPDATE, đủ quan hệ cho {@link DanhGiaMapper#toQuanTri}. */
    private DanhGiaQuanTriResponse docLai(Long id) {
        return danhGiaMapper.toQuanTri(layDanhGia(id));
    }

    private static String rongThanhNull(String chuoi) {
        return chuoi == null || chuoi.isBlank() ? null : chuoi.trim();
    }
}
