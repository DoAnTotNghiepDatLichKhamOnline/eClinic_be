package iuh.fit.se.eclinic.notification.sms;

import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.thongbao.SoanThongBao;
import lombok.RequiredArgsConstructor;

/** Soạn SMS từ đúng khóa mẫu và bộ tham số đã dùng để dựng email lịch hẹn. */
@Component @RequiredArgsConstructor
public class MauSms {
    private static final Set<String> LICH_HEN = Set.of("email.datLich", "email.doiLich", "email.nhacLich",
            "email.nhacLichChoXacNhan", "email.bacSiHuy", "email.doiBacSi", "email.canDoiLich", "email.quanTriHuy",
            "email.benhNhanHuy");
    private static final Set<String> TAI_KHAM = Set.of("email.taiKham", "email.taiKhamDoiNgay", "email.nhacTaiKham");
    private final SoanThongBao soanThongBao;

    public String soan(String khoaMau, String thamSoJson, NgonNgu ngonNgu) {
        String[] p = soanThongBao.thamSo(thamSoJson, ngonNgu);
        String dau = ngonNgu == NgonNgu.EN ? "eClinic: " : "eClinic: ";
        if (TAI_KHAM.contains(khoaMau)) {
            if (p.length != 4) throw new IllegalArgumentException("Mau SMS tai kham can 4 tham so");
            return dau + (ngonNgu == NgonNgu.EN ? "Follow-up appointment for " : "Lich tai kham cua ")
                    + p[0] + ": " + p[1] + ". " + (ngonNgu == NgonNgu.EN ? "Doctor: " : "Bac si: ")
                    + p[2] + ". " + p[3];
        }
        if ("email.lichLamViec".equals(khoaMau)) {
            if (p.length < 10) throw new IllegalArgumentException("Mau SMS lich lam viec khong du tham so");
            return dau + (ngonNgu == NgonNgu.EN ? "Your work schedule: " : "Lich lam viec cua ban: ")
                    + p[0] + " (" + p[1] + " - " + p[2] + "). " + p[5];
        }
        if (!LICH_HEN.contains(khoaMau) && !"email.capLaiLienKet".equals(khoaMau))
            throw new IllegalArgumentException("Khong co mau SMS: " + khoaMau);
        int required = "email.capLaiLienKet".equals(khoaMau) ? 8 : 7;
        if (p.length < required) throw new IllegalArgumentException("Mau SMS lich hen khong du tham so");
        String suKienVi = switch (khoaMau) {
            case "email.datLich" -> "Xac nhan dat lich kham";
            case "email.doiLich" -> "Lich kham da duoc doi";
            case "email.doiBacSi" -> "Lich kham da thay doi bac si";
            case "email.canDoiLich" -> "Lich kham can duoc doi";
            case "email.bacSiHuy", "email.quanTriHuy" -> "Lich kham da bi huy";
            case "email.benhNhanHuy" -> "Da huy lich kham theo yeu cau";
            case "email.nhacLich", "email.nhacLichChoXacNhan" -> "Nhac lich kham";
            case "email.capLaiLienKet" -> "Cap lai lien ket phieu kham";
            default -> "Thong tin lich kham";
        };
        String suKienEn = switch (khoaMau) {
            case "email.datLich" -> "Appointment confirmed";
            case "email.doiLich" -> "Appointment rescheduled";
            case "email.doiBacSi" -> "Doctor changed";
            case "email.canDoiLich" -> "Appointment needs rescheduling";
            case "email.bacSiHuy", "email.quanTriHuy" -> "Appointment cancelled";
            case "email.benhNhanHuy" -> "Appointment cancelled at your request";
            case "email.nhacLich", "email.nhacLichChoXacNhan" -> "Appointment reminder";
            case "email.capLaiLienKet" -> "Appointment link renewed";
            default -> "Appointment update";
        };
        StringBuilder s = new StringBuilder(dau).append(ngonNgu == NgonNgu.EN ? suKienEn : suKienVi);
        if (ngonNgu == NgonNgu.EN) {
            s.append(" for ").append(p[0]).append(". Time: ").append(p[1]).append(". Doctor: ").append(p[2]).append(". Room: ").append(p[3]);
        } else {
            s.append(" cua ").append(p[0]).append(". Thoi gian: ").append(p[1])
             .append(". Bac si: ").append(p[2]).append(". Phong: ").append(p[3]);
        }
        if (!p[4].isBlank()) s.append(" - ").append(p[4]);
        s.append(". Ma tra cuu: ").append(p[5]);
        if ("email.capLaiLienKet".equals(khoaMau) && !p[7].isBlank()) s.append(". So kham: ").append(p[7]);
        if (!p[6].isBlank()) s.append(". Phieu kham: ").append(p[6]);
        if (p.length >= required + 2 && !p[required + 1].isBlank()) s.append(". Tra cuu: ").append(p[required + 1]);
        return s.toString();
    }
}
