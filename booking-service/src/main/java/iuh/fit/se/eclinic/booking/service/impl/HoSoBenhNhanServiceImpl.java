package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.request.HoSoCuaToiRequest;
import iuh.fit.se.eclinic.booking.dto.response.HoSoCuaToiResponse;
import iuh.fit.se.eclinic.booking.mapper.HoSoBenhNhanMapper;
import iuh.fit.se.eclinic.booking.repository.GopHoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.SoDienThoaiHoSoRepository;
import iuh.fit.se.eclinic.booking.service.GopHoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.HoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.LienKetHoSoService;
import iuh.fit.se.eclinic.booking.service.TaiKhoanService;
import iuh.fit.se.eclinic.booking.util.ChuanHoaTen;
import iuh.fit.se.eclinic.booking.util.CheThongTin;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.TrangThaiGopHoSo;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HoSoBenhNhanServiceImpl implements HoSoBenhNhanService {

    private final HoSoBenhNhanRepository hoSoBenhNhanRepository;
    private final TaiKhoanService taiKhoanService;
    private final HoSoBenhNhanMapper hoSoBenhNhanMapper;
    private final LienKetHoSoService lienKetHoSoService;
    private final SoDienThoaiHoSoRepository soDienThoaiHoSoRepository;
    private final GopHoSoBenhNhanService gopHoSoBenhNhanService;
    private final GopHoSoBenhNhanRepository gopHoSoBenhNhanRepository;

    @Override
    public HoSoBenhNhan layTheoId(Long id) {
        return hoSoBenhNhanRepository.findById(id)
                .orElseThrow(() -> new LoiKhongTimThay("HoSoBenhNhan", id));
    }

    @Override
    public Optional<HoSoBenhNhan> timTheoTaiKhoanId(Long taiKhoanId) {
        return hoSoBenhNhanRepository.findByTaiKhoanId(taiKhoanId);
    }

    @Override
    public Optional<HoSoBenhNhan> timTheoCccd(String cccd) {
        return hoSoBenhNhanRepository.findByCccd(cccd);
    }

    @Override
    public Optional<HoSoBenhNhan> timDaLienKetCuaTaiKhoan(Long idTaiKhoan) {
        return hoSoBenhNhanRepository.findByTaiKhoanId(idTaiKhoan)
                .filter(hoSo -> hoSo.getTrangThaiLienKet() == TrangThaiLienKet.DA_LIEN_KET);
    }

    @Override
    public HoSoCuaToiResponse xemCuaToi(Long idTaiKhoan) {
        taiKhoanService.layBenhNhanDangHoatDong(idTaiKhoan);
        HoSoBenhNhan hoSo = hoSoBenhNhanRepository.findByTaiKhoanId(idTaiKhoan)
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.hoSoBenhNhan"));
        return hoSoBenhNhanMapper.toHoSoCuaToi(hoSo, cccdChoDuyet(hoSo.getId()));
    }

    @Override
    @Transactional
    public HoSoCuaToiResponse luuCuaToi(Long idTaiKhoan, HoSoCuaToiRequest request) {
        TaiKhoan taiKhoan = taiKhoanService.layBenhNhanDangHoatDong(idTaiKhoan);
        String cccd = rongThanhNull(request.cccd());
        Optional<HoSoBenhNhan> daCo = hoSoBenhNhanRepository.findByTaiKhoanId(idTaiKhoan);
        HoSoBenhNhan hoSo;
        if (daCo.isEmpty()) {
            if (cccd == null) {
                throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.cccdKhiTaoHoSo");
            }
            Optional<HoSoBenhNhan> theoCccd = hoSoBenhNhanRepository.findByCccdForUpdate(cccd);
            if (theoCccd.isPresent()) {
                // Gắn hồ sơ đã có (tạo khi đặt lịch như khách) vào tài khoản phải qua xác minh
                hoSo = theoCccd.get();
                if (hoSo.getTaiKhoan() != null || lienKetHoSoService.daBiTuChoi(idTaiKhoan, hoSo.getId())) {
                    throw new LoiNghiepVu(MaLoi.CCCD_DA_CO_HO_SO);
                }
                boolean khop = ChuanHoaTen.giongNhau(request.hoTen(), hoSo.getHoTen())
                        && (request.ngaySinh().equals(hoSo.getNgaySinh())
                                || request.soDienThoai().equals(hoSo.getSoDienThoai()));
                lienKetHoSoService.lienKet(taiKhoan, hoSo, khop);
                if (!khop) {
                    // Chờ quản trị viên xác minh: không ghi thông tin trong form lên hồ sơ, chỉ trả trạng thái
                    return hoSoBenhNhanMapper.toHoSoCuaToi(hoSo);
                }
            } else {
                hoSo = new HoSoBenhNhan();
                hoSo.setCccd(cccd);
                hoSo.setTaiKhoan(taiKhoan);
                hoSo.setTrangThaiLienKet(TrangThaiLienKet.DA_LIEN_KET);
            }
        } else {
            hoSo = daCo.get();
            if (hoSo.getTrangThaiLienKet() != TrangThaiLienKet.DA_LIEN_KET) {
                throw new LoiNghiepVu(MaLoi.HO_SO_CHO_XAC_MINH);
            }
            if (cccd != null && !cccd.equals(hoSo.getCccd())) {
                // Số đã ghi (bác sĩ / quản trị viên / chính bệnh nhân) không đổi được, như ở màn hình nhân viên
                if (hoSo.getCccd() != null) {
                    throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.doiCccd");
                }
                themCccd(idTaiKhoan, hoSo, cccd);
            }
        }
        hoSo.setHoTen(ChuanHoaTen.gon(request.hoTen()));
        hoSo.setNgaySinh(request.ngaySinh());
        hoSo.setGioiTinh(request.gioiTinh());
        hoSo.setSoDienThoai(request.soDienThoai());
        hoSo.setDiaChi(rongThanhNull(request.diaChi()));
        hoSo.setSoBaoHiemYTe(rongThanhNull(request.soBaoHiemYTe()));
        hoSo.setTienSuBenhLy(rongThanhNull(request.tienSuBenhLy()));
        // Flush ngay: 2 request tạo cùng lúc thì request sau vi phạm UNIQUE -> 409
        HoSoBenhNhan daLuu = hoSoBenhNhanRepository.saveAndFlush(hoSo);
        soDienThoaiHoSoRepository.ghiNhan(daLuu.getId(), daLuu.getSoDienThoai(), LocalDateTime.now());
        return hoSoBenhNhanMapper.toHoSoCuaToi(daLuu, cccdChoDuyet(daLuu.getId()));
    }

    /**
     * Bệnh nhân thêm CCCD cho hồ sơ đã liên kết mà chưa có CCCD (hồ sơ tạo khi đặt lịch / đối chiếu SĐT). Số chưa thuộc hồ
     * sơ nào thì ghi luôn. Số đã thuộc hồ sơ khác thì KHÔNG ghi và không tự gộp (số tự khai chưa được kiểm chứng, gộp sẽ
     * trao lịch sử khám của hồ sơ kia cho tài khoản này): gửi yêu cầu gộp chờ quản trị viên duyệt, như khi bác sĩ nhập số
     * của hồ sơ thuộc tài khoản khác. Duyệt thì gộp theo luật phase 3.
     */
    private void themCccd(Long idTaiKhoan, HoSoBenhNhan hoSo, String cccd) {
        Long idHoSo = hoSo.getId();
        // 1 số đang chờ xác minh: không nhận số khác (kể cả số còn trống) cho tới khi quản trị viên xử lý yêu cầu đó
        if (gopHoSoBenhNhanRepository.existsByIdHoSoBiGopAndTrangThai(idHoSo, TrangThaiGopHoSo.CHO_DUYET)) {
            throw new LoiNghiepVu(MaLoi.XUNG_DOT_DU_LIEU, "loi.XUNG_DOT_DU_LIEU.cccdDangChoDuyet");
        }
        Optional<HoSoBenhNhan> hoSoGiu = hoSoBenhNhanRepository.findByCccd(cccd)
                .filter(khac -> !khac.getId().equals(idHoSo));
        if (hoSoGiu.isPresent()) {
            // Khoá SĐT rồi 2 hồ sơ, đọc lại hồ sơ này; phần còn lại của form vẫn được lưu
            gopHoSoBenhNhanService.yeuCauGopChoDuyet(hoSoGiu.get().getId(), idHoSo, cccd, idTaiKhoan);
            return;
        }
        // Flush ở cuối luuCuaToi: hồ sơ khác vừa nhận cùng số thì vi phạm UNIQUE -> 409
        hoSo.setCccd(cccd);
        log.info("Tài khoản id={} thêm CCCD cho hồ sơ bệnh nhân id={}", idTaiKhoan, idHoSo);
    }

    /** Số CCCD (đã che) đang chờ phòng khám xác minh cho hồ sơ này, null nếu không có yêu cầu gộp nào đang chờ. */
    private String cccdChoDuyet(Long idHoSo) {
        return gopHoSoBenhNhanRepository.findFirstByIdHoSoBiGopAndTrangThaiOrderByIdDesc(idHoSo,
                TrangThaiGopHoSo.CHO_DUYET)
                .map(yeuCau -> CheThongTin.cccdGiuBonSoCuoi(yeuCau.getCccd()))
                .orElse(null);
    }

    private static String rongThanhNull(String chuoi) {
        return chuoi == null || chuoi.isBlank() ? null : chuoi.trim();
    }

}
