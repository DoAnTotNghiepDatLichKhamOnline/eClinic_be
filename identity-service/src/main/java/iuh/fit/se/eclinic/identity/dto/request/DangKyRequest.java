package iuh.fit.se.eclinic.identity.dto.request;

import java.time.LocalDate;

import iuh.fit.se.eclinic.identity.validation.MatKhauHopLe;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Bệnh nhân tự đăng ký tài khoản bằng SĐT (bắt buộc); email không bắt buộc. Không email thì tài khoản được kích hoạt ngay,
 * có email thì phải bấm liên kết kích hoạt. Họ tên + ngày sinh + SĐT để booking-service tự liên kết hồ sơ đã có.
 */
public record DangKyRequest(

        @NotBlank(message = "{kiemTra.hoTen.batBuoc}")
        @Size(max = 150, message = "{kiemTra.hoTen.toiDa}")
        String hoTen,

        /** Không bắt buộc: dùng để đặt lại mật khẩu khi quên. */
        @Email(message = "{kiemTra.email.dinhDang}")
        @Size(max = 255, message = "{kiemTra.email.toiDa}")
        String email,

        @MatKhauHopLe
        String matKhau,

        @NotBlank(message = "{kiemTra.soDienThoai.batBuoc}")
        @Pattern(regexp = "^0\\d{9}$", message = "{kiemTra.soDienThoai.dinhDang}")
        String soDienThoai,

        @NotNull(message = "{kiemTra.ngaySinh.batBuoc}")
        @Past(message = "{kiemTra.ngaySinh.tuongLai}")
        LocalDate ngaySinh) {

    /** Không in mật khẩu, SĐT, ngày sinh (tránh lộ khi request bị log). */
    @Override
    public String toString() {
        return "DangKyRequest[coEmail=" + (email != null && !email.isBlank()) + "]";
    }

}
