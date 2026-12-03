package iuh.fit.se.eclinic.identity.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Đăng nhập bằng SĐT hoặc email + mật khẩu. {@code tenDangNhap} có dạng SĐT (0 + 9 số, bỏ khoảng trắng / dấu chấm / gạch
 * ngang) thì tra theo SĐT, còn lại tra theo email. Trường cũ {@code email} vẫn nhận (trang nhân viên, client cũ).
 */
public record DangNhapRequest(

        @JsonAlias("email")
        @NotBlank(message = "{kiemTra.tenDangNhap.batBuoc}")
        @Size(max = 255, message = "{kiemTra.email.toiDa}")
        String tenDangNhap,

        @NotBlank(message = "{kiemTra.matKhau.batBuoc}")
        @Size(max = 1000, message = "{kiemTra.matKhau.quaDai}")
        String matKhau) {

    /** Không in mật khẩu, tên đăng nhập (tránh lộ khi request bị log). */
    @Override
    public String toString() {
        return "DangNhapRequest[]";
    }

}
