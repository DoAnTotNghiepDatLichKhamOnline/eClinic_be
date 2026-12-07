package iuh.fit.se.eclinic.common.enums;

/** Kênh của 1 dòng chờ gửi của booking-service (hàng SU_KIEN của hang_cho_gui). */
public enum KenhThongBao {

    /** Thông báo trong ứng dụng, gửi cho 1 tài khoản. */
    CHUONG,

    /** Email, gửi tới 1 địa chỉ (người nhận có thể không có tài khoản). */
    EMAIL,

    /** SMS chăm sóc khách hàng, gửi tới số điện thoại người đặt lịch. */
    SMS

}
