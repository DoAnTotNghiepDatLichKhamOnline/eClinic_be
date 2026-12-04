package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.response.HoSoBenhNhanDongResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoBenhNhanQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichHenTrongCaResponse;
import iuh.fit.se.eclinic.booking.mapper.LichHenMapper;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository.SoLichHenTheoHoSo;
import iuh.fit.se.eclinic.booking.repository.SoDienThoaiHoSoRepository;
import iuh.fit.se.eclinic.booking.service.GopHoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.HoSoNguoiBenhService;
import iuh.fit.se.eclinic.booking.service.KetQuaGop;
import iuh.fit.se.eclinic.booking.service.KetQuaSuaHoSo;
import iuh.fit.se.eclinic.booking.service.QuanLyHoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.util.CheThongTin;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.util.MaNguoiBenh;
import iuh.fit.se.eclinic.common.util.MauTimKiem;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuanLyHoSoBenhNhanServiceImpl implements QuanLyHoSoBenhNhanService {

    /** Số CCCD chỉ được tra khi gõ đủ 12 số: gõ 1 phần số CCCD không dò ra được hồ sơ nào. */
    private static final String DANG_CCCD = "\\d{12}";

    private final HoSoBenhNhanRepository hoSoBenhNhanRepository;
    private final LichHenRepository lichHenRepository;
    private final LichHenMapper lichHenMapper;
    private final SoDienThoaiHoSoRepository soDienThoaiHoSoRepository;
    private final GopHoSoBenhNhanService gopHoSoBenhNhanService;
    private final EntityManager entityManager;
    private final HoSoNguoiBenhService hoSoNguoiBenhService;

    @Override
    public TrangDuLieu<HoSoBenhNhanDongResponse> danhSach(String tuKhoa, TrangThaiLienKet trangThaiLienKet, int trang,
            int kichThuoc) {
        String daCat = tuKhoa == null ? "" : tuKhoa.trim();
        // Mã người bệnh (kể cả mã của hồ sơ đã bị gộp) -> đúng 1 hồ sơ
        Long idTheoMa = MaNguoiBenh.DANG.matcher(daCat).matches()
                ? hoSoNguoiBenhService.timTheoMa(daCat).map(HoSoBenhNhan::getId).orElse(null)
                : null;
        Page<HoSoBenhNhan> ketQua = hoSoBenhNhanRepository.timChoQuanTri(MauTimKiem.chua(daCat),
                daCat.matches(DANG_CCCD) ? daCat : null, idTheoMa, trangThaiLienKet,
                PageRequest.of(trang, kichThuoc));
        List<Long> idCacHoSo = ketQua.getContent().stream().map(HoSoBenhNhan::getId).toList();
        Map<Long, Long> soLichHen = idCacHoSo.isEmpty() ? Map.of()
                : lichHenRepository.demTheoHoSo(idCacHoSo).stream()
                        .collect(Collectors.toMap(SoLichHenTheoHoSo::getIdHoSo, SoLichHenTheoHoSo::getSoLichHen));
        return TrangDuLieu.tu(ketQua.map(hoSo -> new HoSoBenhNhanDongResponse(hoSo.getId(), hoSo.getMaNguoiBenh(),
                hoSo.getHoTen(), hoSo.getNgaySinh(), hoSo.getGioiTinh(), hoSo.getSoDienThoai(),
                CheThongTin.cccdGiuBonSoCuoi(hoSo.getCccd()), hoSo.getDiaChi(), hoSo.getTaiKhoan() != null,
                hoSo.getTrangThaiLienKet(), soLichHen.getOrDefault(hoSo.getId(), 0L), hoSo.getNgayTao())));
    }

    @Override
    public TrangDuLieu<LichHenTrongCaResponse> lichHen(Long idHoSoBenhNhan, int trang, int kichThuoc) {
        if (!hoSoBenhNhanRepository.existsById(idHoSoBenhNhan)) {
            throw new LoiKhongTimThay("HoSoBenhNhan", idHoSoBenhNhan);
        }
        return TrangDuLieu.tu(lichHenRepository.timCuaHoSo(idHoSoBenhNhan, PageRequest.of(trang, kichThuoc))
                .map(lichHen -> lichHenMapper.toTrongCaResponse(lichHen, true)));
    }

    @Override
    public HoSoBenhNhanQuanTriResponse xem(Long id) {
        return toResponse(hoSoBenhNhanRepository.findById(id)
                .orElseThrow(() -> new LoiKhongTimThay("HoSoBenhNhan", id)));
    }

    @Override
    @Transactional
    public KetQuaSuaHoSo sua(Long id, SuaHoSoBenhNhanRequest request, Long idNguoiSua, LoaiNguoiThucHien loai,
            Long idLichHen) {
        // Đọc chưa khoá: đường gộp hồ sơ phải khoá SĐT trước hồ sơ (thứ tự khoá như lúc đặt lịch)
        HoSoBenhNhan docTruoc = hoSoBenhNhanRepository.findById(id)
                .orElseThrow(() -> new LoiKhongTimThay("HoSoBenhNhan", id));
        String cccd = HoSoBenhNhanForm.rongThanhNull(request.cccd());
        if (cccd != null && docTruoc.getCccd() == null) {
            Optional<HoSoBenhNhan> hoSoGiu = hoSoBenhNhanRepository.findByCccd(cccd)
                    .filter(khac -> !khac.getId().equals(id));
            if (hoSoGiu.isPresent()) {
                return gopHoSoBenhNhanService.suaRoiGop(hoSoGiu.get().getId(), id, request, loai, idNguoiSua,
                        idLichHen);
            }
        }
        // Khoá dòng hồ sơ như lúc đặt lịch để lần đặt đang chạy không đọc dữ liệu sửa dở; đọc lại sau khi khoá
        HoSoBenhNhan hoSo = hoSoBenhNhanRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new LoiKhongTimThay("HoSoBenhNhan", id));
        entityManager.refresh(hoSo);
        if (cccd != null && !cccd.equals(hoSo.getCccd())) {
            String cccdCu = hoSo.getCccd();
            if (cccdCu != null) {
                // Sửa số CCCD đã có (đối chiếu thấy nhập sai): không bao giờ tự gộp; số mới đã thuộc hồ sơ khác thì từ chối
                if (hoSoBenhNhanRepository.findByCccd(cccd).filter(khac -> !khac.getId().equals(id)).isPresent()) {
                    throw new LoiNghiepVu(MaLoi.CCCD_DA_CO_HO_SO, "loi.CCCD_DA_CO_HO_SO.doiCccd");
                }
                log.info("Sửa CCCD hồ sơ bệnh nhân id={}: {} -> {}, người sửa id={} ({})", id,
                        CheThongTin.cccdGiuBonSoCuoi(cccdCu), CheThongTin.cccdGiuBonSoCuoi(cccd), idNguoiSua, loai);
            }
            hoSo.setCccd(cccd);
        }
        HoSoBenhNhanForm.gan(hoSo, request);
        // Flush ngay: số CCCD vừa được hồ sơ khác nhận cùng lúc vi phạm UNIQUE -> 409 XUNG_DOT_DU_LIEU
        hoSoBenhNhanRepository.saveAndFlush(hoSo);
        soDienThoaiHoSoRepository.ghiNhan(id, hoSo.getSoDienThoai(), LocalDateTime.now());
        log.info("Tài khoản id={} sửa hồ sơ bệnh nhân id={}", idNguoiSua, id);
        return new KetQuaSuaHoSo(id, KetQuaGop.KHONG_GOP);
    }

    private static HoSoBenhNhanQuanTriResponse toResponse(HoSoBenhNhan hoSo) {
        return new HoSoBenhNhanQuanTriResponse(hoSo.getId(), hoSo.getMaNguoiBenh(), hoSo.getCccd(), hoSo.getHoTen(),
                hoSo.getNgaySinh(), hoSo.getGioiTinh(), hoSo.getSoDienThoai(), hoSo.getDiaChi(), hoSo.getSoBaoHiemYTe(),
                hoSo.getTrangThaiLienKet(), hoSo.getTaiKhoan() == null ? null : hoSo.getTaiKhoan().getId(),
                hoSo.getNgayTao());
    }

}
