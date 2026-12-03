package iuh.fit.se.eclinic.booking.dto.request;

import java.time.LocalDate;

import iuh.fit.se.eclinic.common.enums.GioiTinh;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Thông tin người khám trên form đặt lịch. Hồ sơ được nhận diện bằng SĐT + họ tên + ngày sinh, không nhận CCCD hay số
 * thẻ BHYT (bác sĩ ghi lúc khám); {@code coBaoHiemYTe} chỉ là người khám khai có BHYT hay không (null = không).
 */
public record BenhNhanRequest(
        @NotBlank(message = "{kiemTra.hoTen.batBuoc}")
        @Size(max = 150, message = "{kiemTra.hoTen.toiDa}")
        String hoTen,

        @NotNull(message = "{kiemTra.ngaySinh.batBuoc}")
        @PastOrPresent(message = "{kiemTra.ngaySinh.tuongLai}")
        LocalDate ngaySinh,

        @NotNull(message = "{kiemTra.gioiTinh.batBuoc}")
        GioiTinh gioiTinh,

        @NotBlank(message = "{kiemTra.soDienThoai.batBuoc}")
        @Pattern(regexp = "^0\\d{9}$", message = "{kiemTra.soDienThoai.dinhDang}")
        String soDienThoai,

        @Email(message = "{kiemTra.email.khongHopLe}")
        @Size(max = 255, message = "{kiemTra.email.toiDa}")
        String email,

        Boolean coBaoHiemYTe,

        @Size(max = 500, message = "{kiemTra.diaChi.toiDa}")
        String diaChi) {
}
