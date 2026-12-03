package iuh.fit.se.eclinic.identity.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Yêu cầu gửi liên kết đặt lại mật khẩu, theo SĐT hoặc email. Liên kết chỉ đi tới email của tài khoản: tài khoản chưa có
 * email thì không gửi được gì (vẫn trả cùng 1 thông báo). Trường cũ {@code email} vẫn nhận.
 */
public record QuenMatKhauRequest(

        @JsonAlias("email")
        @NotBlank(message = "{kiemTra.tenDangNhap.batBuoc}")
        @Size(max = 255, message = "{kiemTra.email.toiDa}")
        String tenDangNhap) {
}
