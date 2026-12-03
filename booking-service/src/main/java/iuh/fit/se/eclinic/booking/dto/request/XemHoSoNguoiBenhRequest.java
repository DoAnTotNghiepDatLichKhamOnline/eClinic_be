package iuh.fit.se.eclinic.booking.dto.request;

import jakarta.validation.constraints.Pattern;

/**
 * Xem đầy đủ hồ sơ người bệnh: 4 số cuối của 1 SĐT đã dùng cho hồ sơ, gửi trong body (không đặt trên URL) để 4 số không
 * nằm trong log truy cập. Không bắt buộc với chủ hồ sơ đang đăng nhập (tài khoản đã liên kết hồ sơ).
 */
public record XemHoSoNguoiBenhRequest(
        @Pattern(regexp = "^(\\d{4})?$", message = "{kiemTra.bonSoCuoi.dinhDang}")
        String bonSoCuoi) {
}
