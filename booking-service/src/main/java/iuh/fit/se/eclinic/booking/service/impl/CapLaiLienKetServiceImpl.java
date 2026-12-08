package iuh.fit.se.eclinic.booking.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.config.PhieuKhamProperties;
import iuh.fit.se.eclinic.booking.dto.request.CapLaiLienKetRequest;
import iuh.fit.se.eclinic.booking.dto.request.KhachCapLaiLienKetRequest;
import iuh.fit.se.eclinic.booking.dto.request.TraCuuPhieuKhamRequest;
import iuh.fit.se.eclinic.booking.dto.response.CapLaiLienKetResponse;
import iuh.fit.se.eclinic.booking.dto.response.GuiLaiLienKetResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichHenTrongCaResponse;
import iuh.fit.se.eclinic.booking.dto.response.TraCuuPhieuKhamResponse;
import iuh.fit.se.eclinic.booking.mapper.LichHenMapper;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhAnChiDocRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.SoDienThoaiHoSoRepository;
import iuh.fit.se.eclinic.booking.service.CapLaiLienKetService;
import iuh.fit.se.eclinic.booking.service.GioiHanCapLaiLienKetService;
import iuh.fit.se.eclinic.booking.service.GioiHanTraCuuPhieuKhamService;
import iuh.fit.se.eclinic.booking.service.LichSuLichHenService;
import iuh.fit.se.eclinic.booking.service.NguoiThucHien;
import iuh.fit.se.eclinic.booking.service.QuanLyCaService;
import iuh.fit.se.eclinic.booking.service.TaiKhoanService;
import iuh.fit.se.eclinic.booking.service.ThongBaoLichHenService;
import iuh.fit.se.eclinic.booking.util.CheThongTin;
import iuh.fit.se.eclinic.booking.util.LienHeLichHen;
import iuh.fit.se.eclinic.common.config.SoKhamProperties;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.catalog.BacSi;
import iuh.fit.se.eclinic.common.enums.CachCapLai;
import iuh.fit.se.eclinic.common.enums.SuKienLichHen;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.thongbao.VanBanHeThong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Log không ghi CCCD, SĐT, email hay mã phiếu khám: chỉ id lịch hẹn / mã tra cứu. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CapLaiLienKetServiceImpl implements CapLaiLienKetService {

    private static final int SO_LICH_HEN_TOI_DA = 50;
    private static final int SO_KY_TU_DOI_CHIEU = 4;
    private static final Pattern DANG_MA_PHIEU_KHAM = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final LichHenRepository lichHenRepository;
    private final SoDienThoaiHoSoRepository soDienThoaiHoSoRepository;
    private final HoSoBenhAnChiDocRepository hoSoBenhAnChiDocRepository;
    private final QuanLyCaService quanLyCaService;
    private final TaiKhoanService taiKhoanService;
    private final GioiHanCapLaiLienKetService gioiHanCapLaiLienKetService;
    private final GioiHanTraCuuPhieuKhamService gioiHanTraCuuPhieuKhamService;
    private final LichSuLichHenService lichSuLichHenService;
    private final ThongBaoLichHenService thongBaoLichHenService;
    private final PhieuKhamProperties phieuKhamProperties;
    private final SoKhamProperties soKhamProperties;
    private final LichHenMapper lichHenMapper;

    @Override
    public CapLaiLienKetResponse quanTri(Long idTaiKhoan, Long idLichHen, CapLaiLienKetRequest request) {
        NguoiThucHien nguoi = NguoiThucHien.quanTri(quanLyCaService.layQuanTriVien(idTaiKhoan));
        LichHen lichHen = lichHenRepository.timTheoIdKemChiTiet(idLichHen)
                .orElseThrow(CapLaiLienKetServiceImpl::khongTimThay);
        return capLai(lichHen, request, nguoi);
    }

    @Override
    public CapLaiLienKetResponse bacSi(Long idTaiKhoan, Long idLichHen, CapLaiLienKetRequest request) {
        BacSi bacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoan);
        LichHen lichHen = lichHenRepository.timTheoIdKemChiTiet(idLichHen)
                .filter(timThay -> timThay.getBacSi().getId().equals(bacSi.getId()))
                .orElseThrow(CapLaiLienKetServiceImpl::khongTimThay);
        return capLai(lichHen, request, NguoiThucHien.bacSi(bacSi));
    }

    @Override
    public void khach(KhachCapLaiLienKetRequest request, String diaChiIp) {
        String soDienThoai = request.soDienThoai().trim();
        String maTraCuu = rongThanhNull(request.maTraCuu());
        if (maTraCuu == null) {
            khachTheoSoDienThoai(soDienThoai, diaChiIp);
            return;
        }
        maTraCuu = maTraCuu.toUpperCase(Locale.ROOT);
        gioiHanCapLaiLienKetService.ghiNhan(maTraCuu, diaChiIp);
        LichHen lichHen = lichHenRepository.timTheoMaTraCuu(maTraCuu).orElse(null);
        if (lichHen == null) {
            log.info("Khách xin cấp lại liên kết: không có lịch hẹn {}", maTraCuu);
            return;
        }
        LichHen hienHanh = hienHanh(lichHen);
        if (!soDienThoaiKhop(hienHanh, soDienThoai)) {
            log.info("Khách xin cấp lại liên kết lịch hẹn id={}: SĐT không khớp", hienHanh.getId());
            return;
        }
        guiLai(hienHanh);
    }

    /**
     * Khách quên cả mã tra cứu: gửi lại phiếu khám của lịch hẹn đặt gần nhất có SĐT này (cùng SĐT mà 4 số cuối đối chiếu).
     * Link chỉ đi tới SĐT / email đã lưu của lịch hẹn, nên người nhập SĐT của người khác không xem được gì.
     */
    private void khachTheoSoDienThoai(String soDienThoai, String diaChiIp) {
        gioiHanCapLaiLienKetService.ghiNhanTheoSoDienThoai(soDienThoai, diaChiIp);
        LichHen moiNhat = lichHenRepository.timMoiNhatTheoSoDienThoai(soDienThoai, Limit.of(1)).stream()
                .findFirst().orElse(null);
        if (moiNhat == null) {
            log.info("Khách xin cấp lại liên kết không kèm mã tra cứu: không có lịch hẹn nào của SĐT này");
            return;
        }
        guiLai(hienHanh(moiNhat));
    }

    @Override
    public GuiLaiLienKetResponse khachTheoPhieu(String maPhieuKham, String diaChiIp) {
        // Mã sai dạng thì khỏi tra DB, như PhieuKhamServiceImpl / HuyDoiLichServiceImpl
        if (maPhieuKham == null || !DANG_MA_PHIEU_KHAM.matcher(maPhieuKham).matches()) {
            throw khongTimThay();
        }
        LichHen lichHen = lichHenRepository.timTheoMaPhieuKham(maPhieuKham)
                // Collation của cột không phân biệt hoa thường; mã phải khớp từng ký tự
                .filter(timThay -> timThay.getMaTokenPhieuKham().equals(maPhieuKham))
                .orElseThrow(CapLaiLienKetServiceImpl::khongTimThay);
        gioiHanCapLaiLienKetService.ghiNhan(lichHen.getMaTraCuu(), diaChiIp);
        return guiLai(hienHanh(lichHen));
    }

    /** Gửi lại link phiếu khám qua email và SMS (kênh nào có thì gửi), ghi lịch sử; trả nơi đã gửi (đã che). */
    private GuiLaiLienKetResponse guiLai(LichHen hienHanh) {
        String email = thongBaoLichHenService.emailCapLaiLienKet(hienHanh, lienKetSoKham(hienHanh));
        String soDienThoai = LienHeLichHen.soDienThoai(hienHanh);
        String coSoDienThoai = soDienThoai == null || soDienThoai.isBlank() ? null : soDienThoai;
        GuiLaiLienKetResponse ketQua = new GuiLaiLienKetResponse(CheThongTin.soDienThoai(coSoDienThoai),
                CheThongTin.email(email));
        if (ketQua.soDienThoaiDaGui() == null && ketQua.emailDaGui() == null) {
            log.info("Khách xin cấp lại liên kết lịch hẹn id={}: lịch hẹn không có SĐT lẫn email", hienHanh.getId());
            return ketQua;
        }
        String noiNhan = Stream.of(ketQua.soDienThoaiDaGui(), ketQua.emailDaGui())
                .filter(Objects::nonNull).collect(Collectors.joining(", "));
        lichSuLichHenService.ghi(hienHanh, SuKienLichHen.CAP_LAI_LIEN_KET, NguoiThucHien.KHACH,
                VanBanHeThong.ghi("heThong.capLaiTuDong", noiNhan), null);
        log.info("Khách xin cấp lại liên kết lịch hẹn id={}: đã xếp SMS={} email={}", hienHanh.getId(),
                ketQua.soDienThoaiDaGui() != null, ketQua.emailDaGui() != null);
        return ketQua;
    }

    @Override
    @Transactional(readOnly = true)
    public TraCuuPhieuKhamResponse khachTraCuu(TraCuuPhieuKhamRequest request, String diaChiIp) {
        String maTraCuu = request.maTraCuu().trim().toUpperCase(Locale.ROOT);
        String bonSoCuoi = request.bonSoCuoi().trim();
        gioiHanTraCuuPhieuKhamService.kiemTraKhoa(maTraCuu, diaChiIp);
        LichHen hienHanh = lichHenRepository.timTheoMaTraCuu(maTraCuu).map(this::hienHanh).orElse(null);
        if (hienHanh == null || !khopBonSoCuoi(hienHanh, bonSoCuoi)) {
            gioiHanTraCuuPhieuKhamService.ghiNhanSai(maTraCuu, diaChiIp);
            log.info("Khách mở phiếu khám bằng mã tra cứu {} (lịch hẹn id={}): không có mã hoặc 4 số cuối không khớp",
                    maTraCuu, hienHanh == null ? null : hienHanh.getId());
            // Mã không có và 4 số cuối sai cùng 1 lỗi, không lộ mã nào có thật
            throw new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.traCuuPhieuKham");
        }
        gioiHanTraCuuPhieuKhamService.xoa(maTraCuu);
        log.info("Khách mở phiếu khám bằng mã tra cứu {}: lịch hẹn id={}", maTraCuu, hienHanh.getId());
        return new TraCuuPhieuKhamResponse(hienHanh.getMaTokenPhieuKham());
    }

    @Override
    @Transactional(readOnly = true)
    public List<LichHenTrongCaResponse> bacSiTimTheoCccd(Long idTaiKhoan, String cccd) {
        Long idBacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoan).getId();
        return lichHenRepository.timCuaBacSiTheoCccd(idBacSi, cccd, Limit.of(SO_LICH_HEN_TOI_DA)).stream()
                .map(lichHen -> lichHenMapper.toTrongCaResponse(lichHen, false))
                .toList();
    }

    private CapLaiLienKetResponse capLai(LichHen lichHen, CapLaiLienKetRequest request, NguoiThucHien nguoi) {
        String cccd = rongThanhNull(request.cccd());
        String soDienThoai = rongThanhNull(request.soDienThoai());
        if ((cccd == null) == (soDienThoai == null)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.cccdHoacSoDienThoai");
        }
        LichHen hienHanh = hienHanh(lichHen);
        if (cccd != null && !cccdKhop(hienHanh, cccd)) {
            log.warn("Cấp lại liên kết lịch hẹn id={} bị từ chối: CCCD không khớp (người làm: {})", hienHanh.getId(),
                    nguoi.loai());
            throw new LoiNghiepVu(MaLoi.CCCD_KHONG_KHOP);
        }
        // SĐT: SĐT liên hệ của lịch hẹn, hoặc 1 SĐT của hồ sơ (lịch hẹn mới không có CCCD để đối chiếu)
        if (soDienThoai != null && !soDienThoaiKhop(hienHanh, soDienThoai) && !soDienThoaiHoSoRepository
                .existsByHoSoBenhNhanIdAndSoDienThoai(hienHanh.getHoSoBenhNhan().getId(), soDienThoai)) {
            log.warn("Cấp lại liên kết lịch hẹn id={} bị từ chối: SĐT không khớp (người làm: {})", hienHanh.getId(),
                    nguoi.loai());
            throw new LoiNghiepVu(MaLoi.CCCD_KHONG_KHOP, "loi.CCCD_KHONG_KHOP.soDienThoai");
        }
        String maSoKham = hoSoBenhAnChiDocRepository.timMaSoKhamTheoLichHen(hienHanh.getId()).orElse(null);
        String lienKetSoKham = maSoKham == null ? null : soKhamProperties.lienKet(maSoKham);
        CapLaiLienKetResponse ketQua;
        String lyDo;
        if (request.cachGui() == CachCapLai.EMAIL) {
            String email = thongBaoLichHenService.emailCapLaiLienKet(hienHanh, lienKetSoKham);
            if (email == null) {
                throw new LoiNghiepVu(MaLoi.KHONG_CO_EMAIL_NHAN);
            }
            String emailDaChe = CheThongTin.email(email);
            lyDo = VanBanHeThong.ghi("heThong.capLaiQuaEmail", emailDaChe);
            ketQua = new CapLaiLienKetResponse(hienHanh.getId(), hienHanh.getMaTraCuu(), CachCapLai.EMAIL, emailDaChe,
                    null, null, null, null);
        } else {
            String maPhieuKham = hienHanh.getMaTokenPhieuKham();
            lyDo = VanBanHeThong.ghi("heThong.capLaiTrenManHinh", null);
            ketQua = new CapLaiLienKetResponse(hienHanh.getId(), hienHanh.getMaTraCuu(), CachCapLai.MAN_HINH, null,
                    maPhieuKham, phieuKhamProperties.lienKet(maPhieuKham), maSoKham, lienKetSoKham);
        }
        lichSuLichHenService.ghi(hienHanh, SuKienLichHen.CAP_LAI_LIEN_KET, nguoi, lyDo, null);
        log.info("Cấp lại liên kết lịch hẹn id={} (chọn id={}) bằng {} (người làm: {})", hienHanh.getId(),
                lichHen.getId(), request.cachGui(), nguoi.loai());
        return ketQua;
    }

    /** Lịch hẹn mới nhất của chuỗi đổi lịch bắt đầu từ lịch hẹn này (chính nó nếu chưa đổi). */
    private LichHen hienHanh(LichHen lichHen) {
        LichHen hienHanh = lichHen;
        for (LichHen moi = lichHenRepository.findByLichHenCuId(hienHanh.getId()).orElse(null); moi != null;
                moi = lichHenRepository.findByLichHenCuId(moi.getId()).orElse(null)) {
            hienHanh = moi;
        }
        return hienHanh;
    }

    private String lienKetSoKham(LichHen lichHen) {
        return hoSoBenhAnChiDocRepository.timMaSoKhamTheoLichHen(lichHen.getId()).map(soKhamProperties::lienKet)
                .orElse(null);
    }

    /** CCCD của hồ sơ bệnh nhân hoặc của người giám hộ trên lịch hẹn; so cả 2 để thời gian không lộ chỗ khớp. */
    private static boolean cccdKhop(LichHen lichHen, String cccd) {
        String cuaGiamHo = lichHen.getNguoiGiamHo() == null ? null : lichHen.getNguoiGiamHo().getCccd();
        boolean khopBenhNhan = bang(lichHen.getHoSoBenhNhan().getCccd(), cccd);
        boolean khopGiamHo = bang(cuaGiamHo, cccd);
        return khopBenhNhan || khopGiamHo;
    }

    /** Cùng thứ tự ưu tiên với hủy / đổi bằng link phiếu khám: SĐT liên hệ, rồi SĐT người giám hộ, rồi SĐT hồ sơ. */
    private static boolean soDienThoaiKhop(LichHen lichHen, String soDienThoai) {
        return bang(soDienThoaiDoiChieu(lichHen), soDienThoai);
    }

    /** 4 số cuối của cùng SĐT mà {@link #soDienThoaiKhop} đối chiếu, so sánh thời gian hằng. */
    private static boolean khopBonSoCuoi(LichHen lichHen, String bonSoCuoi) {
        String daLuu = soDienThoaiDoiChieu(lichHen);
        if (daLuu == null || daLuu.length() < SO_KY_TU_DOI_CHIEU) {
            return false;
        }
        return bang(daLuu.substring(daLuu.length() - SO_KY_TU_DOI_CHIEU), bonSoCuoi);
    }

    /**
     * SĐT liên hệ của lịch hẹn, rồi SĐT người giám hộ, rồi SĐT hồ sơ bệnh nhân. Email lịch hẹn
     * ({@link ThongBaoLichHenServiceImpl}) in đúng SĐT này để khách biết 4 số cuối dùng tra cứu phiếu khám.
     */
    private static String soDienThoaiDoiChieu(LichHen lichHen) {
        return LienHeLichHen.soDienThoai(lichHen);
    }

    private static boolean bang(String daLuu, String daNhap) {
        return daLuu != null && MessageDigest.isEqual(daLuu.getBytes(StandardCharsets.UTF_8),
                daNhap.getBytes(StandardCharsets.UTF_8));
    }

    private static String rongThanhNull(String chuoi) {
        return chuoi == null || chuoi.isBlank() ? null : chuoi.trim();
    }

    private static LoiNghiepVu khongTimThay() {
        return new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.lichHen");
    }

}
