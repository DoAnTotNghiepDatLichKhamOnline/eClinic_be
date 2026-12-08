package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.config.NhacTaiKhamProperties;
import iuh.fit.se.eclinic.booking.config.PhieuKhamProperties;
import iuh.fit.se.eclinic.booking.repository.SuKienThongBaoRepository;
import iuh.fit.se.eclinic.booking.service.LichIcsService;
import iuh.fit.se.eclinic.booking.service.ThongBaoLichHenService;
import iuh.fit.se.eclinic.booking.util.LienHeLichHen;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.booking.SuKienThongBao;
import iuh.fit.se.eclinic.common.entity.catalog.PhongKham;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.entity.medical.HoSoBenhAn;
import iuh.fit.se.eclinic.common.enums.KenhThongBao;
import iuh.fit.se.eclinic.common.enums.LoaiThongBao;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.thongbao.ThamSoThongBao;
import lombok.RequiredArgsConstructor;

/** MANDATORY: phải gọi trong transaction để thông báo và lịch hẹn cùng được ghi hoặc cùng không. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ThongBaoLichHenServiceImpl implements ThongBaoLichHenService {

    private final SuKienThongBaoRepository suKienThongBaoRepository;
    private final PhieuKhamProperties phieuKhamProperties;
    private final NhacTaiKhamProperties nhacTaiKhamProperties;
    private final LichIcsService lichIcsService;

    /** Email kèm tệp lịch .ics: các email tạo / đổi / hủy sự kiện trong lịch của bệnh nhân. */
    private static final Set<String> MAU_KEM_LICH = Set.of("email.datLich", "email.doiLich", "email.doiBacSi",
            "email.canDoiLich", "email.bacSiHuy", "email.quanTriHuy", "email.benhNhanHuy");

    @Override
    public void lichHenMoi(LichHen lichHen) {
        ghi(LoaiThongBao.LICH_HEN_MOI, taiKhoanBacSi(lichHen), lichHen, "thongBao.lichHenMoi", ThamSoThongBao.tao()
                .chu(tenBenhNhan(lichHen)).gioNgay(gioKham(lichHen)).chu(lichHen.getMaTraCuu()));
    }

    @Override
    public void bacSiHuy(LichHen lichHen) {
        ThamSoThongBao thamSo = ThamSoThongBao.tao().chu(tenBacSi(lichHen)).chu(tenBenhNhan(lichHen))
                .gioNgay(gioKham(lichHen)).chu(lichHen.getMaTraCuu()).chu(lichHen.getLyDoHuy());
        for (Long idTaiKhoan : taiKhoanPhiaBenhNhan(lichHen)) {
            ghi(LoaiThongBao.LICH_HEN_BI_TU_CHOI, idTaiKhoan, lichHen, "thongBao.bacSiHuy", thamSo);
        }
        ghiEmail(lichHen, "email.bacSiHuy");
    }

    @Override
    public void quanTriHuy(LichHen lichHen) {
        ThamSoThongBao thamSo = ThamSoThongBao.tao().chu(tenBenhNhan(lichHen)).gioNgay(gioKham(lichHen))
                .chu(lichHen.getMaTraCuu()).chu(lichHen.getLyDoHuy());
        for (Long idTaiKhoan : taiKhoanPhiaBenhNhan(lichHen)) {
            ghi(LoaiThongBao.LICH_HEN_QUAN_TRI_HUY, idTaiKhoan, lichHen, "thongBao.quanTriHuy", thamSo);
        }
        ghi(LoaiThongBao.LICH_HEN_DA_HUY, taiKhoanBacSi(lichHen), lichHen, "thongBao.quanTriHuy.bacSi", thamSo);
        ghiEmail(lichHen, "email.quanTriHuy");
    }

    @Override
    public void quanTriDoi(LichHen lichCu, LichHen lichMoi) {
        ThamSoThongBao thamSo = ThamSoThongBao.tao().chu(tenBenhNhan(lichMoi)).gioNgay(gioKham(lichCu))
                .gioNgay(gioKham(lichMoi)).chu(lichMoi.getMaTraCuu());
        for (Long idTaiKhoan : taiKhoanPhiaBenhNhan(lichMoi)) {
            ghi(LoaiThongBao.LICH_HEN_QUAN_TRI_DOI, idTaiKhoan, lichMoi, "thongBao.quanTriDoi", thamSo);
        }
        if (lichCu.getBacSi().getId().equals(lichMoi.getBacSi().getId())) {
            ghi(LoaiThongBao.LICH_HEN_DA_DOI, taiKhoanBacSi(lichMoi), lichMoi, "thongBao.quanTriDoi.bacSi", thamSo);
            return;
        }
        ghi(LoaiThongBao.LICH_HEN_DA_HUY, taiKhoanBacSi(lichCu), lichCu, "thongBao.quanTriDoiBacSi",
                ThamSoThongBao.tao().chu(tenBenhNhan(lichCu)).gioNgay(gioKham(lichCu)).chu(lichCu.getMaTraCuu()));
        lichHenMoi(lichMoi);
    }

    @Override
    public void benhNhanDaHuy(LichHen lichHen) {
        ThamSoThongBao thamSo = ThamSoThongBao.tao().chu(tenBenhNhan(lichHen)).gioNgay(gioKham(lichHen))
                .chu(lichHen.getMaTraCuu());
        // Hủy bằng link phiếu khám không còn hỏi SĐT: email / SMS xác nhận để chủ lịch biết ngay nếu không phải họ hủy
        ghiEmail(lichHen, "email.benhNhanHuy");
        if (lichHen.getLyDoHuy() == null) {
            ghi(LoaiThongBao.LICH_HEN_DA_HUY, taiKhoanBacSi(lichHen), lichHen, "thongBao.benhNhanDaHuy", thamSo);
            return;
        }
        ghi(LoaiThongBao.LICH_HEN_DA_HUY, taiKhoanBacSi(lichHen), lichHen, "thongBao.benhNhanDaHuy.coLyDo",
                thamSo.chu(lichHen.getLyDoHuy()));
    }

    @Override
    public void benhNhanDaDoi(LichHen lichCu, LichHen lichMoi) {
        if (lichCu.getBacSi().getId().equals(lichMoi.getBacSi().getId())) {
            ghi(LoaiThongBao.LICH_HEN_DA_DOI, taiKhoanBacSi(lichMoi), lichMoi, "thongBao.benhNhanDaDoi",
                    ThamSoThongBao.tao().chu(tenBenhNhan(lichMoi)).gioNgay(gioKham(lichCu)).gioNgay(gioKham(lichMoi))
                            .chu(lichMoi.getMaTraCuu()));
            return;
        }
        ghi(LoaiThongBao.LICH_HEN_DA_HUY, taiKhoanBacSi(lichCu), lichCu, "thongBao.benhNhanDoiBacSi",
                ThamSoThongBao.tao().chu(tenBenhNhan(lichCu)).gioNgay(gioKham(lichCu)).chu(lichCu.getMaTraCuu()));
        lichHenMoi(lichMoi);
    }

    @Override
    public void emailDaNhanLich(LichHen lichHen) {
        ghiEmail(lichHen, "email.datLich");
    }

    @Override
    public void emailDaDoiLich(LichHen lichMoi) {
        ghiEmail(lichMoi, "email.doiLich");
    }

    @Override
    public void emailDoiBacSi(LichHen lichHen) {
        ghiEmail(lichHen, "email.doiBacSi");
    }

    @Override
    public void emailCanDoiLich(LichHen lichHen) {
        ghiEmail(lichHen, "email.canDoiLich");
    }

    @Override
    public String emailCapLaiLienKet(LichHen lichHen, String lienKetSoKham) {
        String thamSo = themSoDienThoai(thamSoEmail(lichHen).chu(lienKetSoKham), lichHen).toJson();
        SuKienThongBao email = emailCho(lichHen);
        if (email != null) {
            email.setKhoaMau("email.capLaiLienKet");
            email.setThamSo(thamSo);
            email.setTepLich(lichIcsService.tao(lichHen, email.getNgonNgu()));
            suKienThongBaoRepository.save(email);
        }
        ghiSms(lichHen, "email.capLaiLienKet", thamSo);
        return email == null ? null : email.getEmailNhan();
    }

    @Override
    public void nhacLich(LichHen lichHen) {
        PhongKham phong = lichHen.getPhongKham();
        ThamSoThongBao thamSo = ThamSoThongBao.tao().chu(tenBenhNhan(lichHen)).gioNgay(gioKham(lichHen))
                .chu(tenBacSi(lichHen)).haiNgonNgu(phong.getTenPhong(), phong.getTenPhongEn())
                .chu(lichHen.getMaTraCuu());
        for (Long idTaiKhoan : taiKhoanPhiaBenhNhan(lichHen)) {
            ghi(LoaiThongBao.NHAC_LICH_KHAM, idTaiKhoan, lichHen, "thongBao.nhacLich", thamSo);
        }
        ghiEmail(lichHen, "email.nhacLich");
    }

    @Override
    public void taiKhamDaHen(HoSoBenhAn benhAn, boolean doiNgay) {
        ghiTaiKham(benhAn, doiNgay ? "thongBao.taiKham.doiNgay" : "thongBao.taiKham",
                doiNgay ? "email.taiKhamDoiNgay" : "email.taiKham");
    }

    @Override
    public void nhacTaiKham(HoSoBenhAn benhAn) {
        ghiTaiKham(benhAn, "thongBao.taiKham.nhac", "email.nhacTaiKham");
    }

    /** Thứ tự tham số của mẫu thông báo tái khám: họ tên bệnh nhân, họ tên bác sĩ, ngày tái khám. */
    private void ghiTaiKham(HoSoBenhAn benhAn, String khoaThongBao, String khoaEmail) {
        LichHen lichHen = benhAn.getLichHen();
        String tenBacSi = benhAn.getBacSi().getTaiKhoan().getHoTen();
        ThamSoThongBao thamSo = ThamSoThongBao.tao().chu(tenBenhNhan(lichHen)).chu(tenBacSi)
                .ngay(benhAn.getNgayTaiKhamDeXuat());
        for (Long idTaiKhoan : taiKhoanPhiaBenhNhan(lichHen)) {
            ghi(LoaiThongBao.NHAC_TAI_KHAM, idTaiKhoan, lichHen, khoaThongBao, thamSo);
        }
        String thamSoTaiKham = ThamSoThongBao.tao().chu(tenBenhNhan(lichHen)).ngay(benhAn.getNgayTaiKhamDeXuat())
                .chu(tenBacSi).chu(phieuKhamProperties.frontendUrl() + nhacTaiKhamProperties.duongDanDatLich()).toJson();
        SuKienThongBao email = emailCho(lichHen);
        if (email != null) {
            email.setKhoaMau(khoaEmail);
            email.setThamSo(thamSoTaiKham);
            suKienThongBaoRepository.save(email);
        }
        ghiSms(lichHen, khoaEmail, thamSoTaiKham);
    }

    /** Thứ tự tham số của mọi mẫu email lịch hẹn, khớp {@code MauEmail} của notification-service. */
    private void ghiEmail(LichHen lichHen, String khoaMau) {
        String thamSo = themSoDienThoai(thamSoEmail(lichHen), lichHen).toJson();
        SuKienThongBao email = emailCho(lichHen);
        if (email != null) {
            email.setKhoaMau(khoaMau);
            email.setThamSo(thamSo);
            if (MAU_KEM_LICH.contains(khoaMau)) {
                email.setTepLich(lichIcsService.tao(lichHen, email.getNgonNgu()));
            }
            suKienThongBaoRepository.save(email);
        }
        // SMS là sự kiện độc lập, dùng cùng mẫu/tham số nhưng có số điện thoại làm người nhận.
        ghiSms(lichHen, khoaMau, thamSo);
    }

    private void ghiSms(LichHen lichHen, String khoaMau, String thamSo) {
        String soDienThoai = LienHeLichHen.soDienThoai(lichHen);
        if (soDienThoai == null || soDienThoai.isBlank()) return;
        TaiKhoan taiKhoanDat = lichHen.getTaiKhoanDat();
        NgonNgu ngonNgu = taiKhoanDat != null ? taiKhoanDat.getNgonNgu() : lichHen.getNgonNgu();
        SuKienThongBao sms = new SuKienThongBao();
        sms.setKenh(KenhThongBao.SMS);
        sms.setSoDienThoaiNhan(soDienThoai);
        sms.setNgonNgu(ngonNgu == null ? NgonNgu.VI : ngonNgu);
        sms.setIdLichHen(lichHen.getId());
        sms.setKhoaMau(khoaMau);
        sms.setThamSo(thamSo);
        suKienThongBaoRepository.save(sms);
    }

    /**
     * 7 tham số đầu: họ tên, giờ khám, bác sĩ, phòng, tầng, mã tra cứu, link phiếu khám. Mẫu cấp lại liên kết thêm
     * link sổ khám; sau cùng luôn là 2 tham số của {@link #themSoDienThoai}.
     */
    private ThamSoThongBao thamSoEmail(LichHen lichHen) {
        PhongKham phong = lichHen.getPhongKham();
        return ThamSoThongBao.tao().chu(tenBenhNhan(lichHen)).gioNgay(gioKham(lichHen))
                .chu(tenBacSi(lichHen)).haiNgonNgu(phong.getTenPhong(), phong.getTenPhongEn())
                .haiNgonNgu(phong.getTang(), phong.getTangEn()).chu(lichHen.getMaTraCuu())
                .chu(phieuKhamProperties.lienKet(lichHen.getMaTokenPhieuKham()));
    }

    /**
     * 3 tham số cuối: SĐT đặt lịch (đúng SĐT mà tra cứu phiếu khám bằng 4 số cuối đối chiếu), link trang tra cứu và
     * email nhận thông báo (rỗng khi không có). Email xếp hàng trước khi có các tham số này vẫn soạn được, chỉ thiếu dòng
     * SĐT / email.
     */
    private ThamSoThongBao themSoDienThoai(ThamSoThongBao thamSo, LichHen lichHen) {
        return thamSo.chu(LienHeLichHen.soDienThoai(lichHen))
                .chu(phieuKhamProperties.lienKetTraCuu())
                .chu(LienHeLichHen.email(lichHen));
    }

    /** Dòng email chờ gửi cho người đặt lịch hẹn này, đã có địa chỉ và ngôn ngữ, chưa có mẫu. */
    private static SuKienThongBao emailCho(LichHen lichHen) {
        TaiKhoan taiKhoanDat = lichHen.getTaiKhoanDat();
        String emailNhan = LienHeLichHen.email(lichHen);
        if (emailNhan == null) {
            return null;
        }
        NgonNgu ngonNgu = taiKhoanDat != null ? taiKhoanDat.getNgonNgu() : lichHen.getNgonNgu();
        SuKienThongBao suKien = new SuKienThongBao();
        suKien.setKenh(KenhThongBao.EMAIL);
        suKien.setEmailNhan(emailNhan);
        suKien.setNgonNgu(ngonNgu == null ? NgonNgu.VI : ngonNgu);
        suKien.setIdLichHen(lichHen.getId());
        return suKien;
    }

    private void ghi(LoaiThongBao loai, Long idTaiKhoan, LichHen lichHen, String khoaMau, ThamSoThongBao thamSo) {
        SuKienThongBao suKien = new SuKienThongBao();
        suKien.setLoai(loai);
        suKien.setIdTaiKhoan(idTaiKhoan);
        suKien.setIdLichHen(lichHen.getId());
        suKien.setKhoaMau(khoaMau);
        suKien.setThamSo(thamSo.toJson());
        suKienThongBaoRepository.save(suKien);
    }

    private static Long taiKhoanBacSi(LichHen lichHen) {
        return lichHen.getBacSi().getTaiKhoan().getId();
    }

    /** Tài khoản đã đặt và tài khoản của hồ sơ bệnh nhân, bỏ null, mỗi tài khoản 1 lần. */
    static Set<Long> taiKhoanPhiaBenhNhan(LichHen lichHen) {
        Set<Long> cacId = new LinkedHashSet<>();
        TaiKhoan taiKhoanDat = lichHen.getTaiKhoanDat();
        if (taiKhoanDat != null) {
            cacId.add(taiKhoanDat.getId());
        }
        TaiKhoan chuHoSo = lichHen.getHoSoBenhNhan().getTaiKhoan();
        if (chuHoSo != null) {
            cacId.add(chuHoSo.getId());
        }
        return cacId;
    }

    /** Họ tên người đặt đã nhập cho lượt khám này; lịch hẹn tạo trước V10 thì lấy của hồ sơ. */
    private static String tenBenhNhan(LichHen lichHen) {
        return lichHen.getHoTenDaNhap() != null ? lichHen.getHoTenDaNhap() : lichHen.getHoSoBenhNhan().getHoTen();
    }

    /** Chỉ họ tên; chữ "Bác sĩ" / "Dr." nằm trong mẫu của từng ngôn ngữ. */
    private static String tenBacSi(LichHen lichHen) {
        return lichHen.getBacSi().getTaiKhoan().getHoTen();
    }

    private static LocalDateTime gioKham(LichHen lichHen) {
        return lichHen.getKhungGio().getGioBatDau();
    }
}
