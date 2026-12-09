package iuh.fit.se.eclinic.booking.util;

import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;

/**
 * SĐT và email nhận thông báo của 1 lịch hẹn. Phiếu khám, email / SMS lịch hẹn, tra cứu bằng 4 số cuối và cấp lại liên kết
 * đều dùng đúng 2 giá trị này để khách thấy cùng 1 SĐT / email ở mọi nơi.
 */
public final class LienHeLichHen {

    private LienHeLichHen() {
    }

    /** SĐT liên hệ của lịch hẹn, rồi SĐT người giám hộ, rồi SĐT hồ sơ bệnh nhân. */
    public static String soDienThoai(LichHen lichHen) {
        String daLuu = lichHen.getSoDienThoaiLienHe();
        if (daLuu == null && lichHen.getNguoiGiamHo() != null) {
            daLuu = lichHen.getNguoiGiamHo().getSoDienThoai();
        }
        if (daLuu == null) {
            daLuu = lichHen.getHoSoBenhNhan().getSoDienThoai();
        }
        return daLuu;
    }

    /** Email đã nhập khi đặt lịch, không có thì email của tài khoản đặt; null khi không có cả 2. */
    public static String email(LichHen lichHen) {
        String email = lichHen.getEmailLienHe();
        TaiKhoan taiKhoanDat = lichHen.getTaiKhoanDat();
        if ((email == null || email.isBlank()) && taiKhoanDat != null) {
            email = taiKhoanDat.getEmail();
        }
        return email == null || email.isBlank() ? null : email;
    }

}
