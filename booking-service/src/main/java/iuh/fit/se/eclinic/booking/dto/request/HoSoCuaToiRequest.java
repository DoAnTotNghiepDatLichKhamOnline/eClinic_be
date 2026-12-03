package iuh.fit.se.eclinic.booking.dto.request;

import java.time.LocalDate;

import iuh.fit.se.eclinic.common.enums.GioiTinh;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Bệnh nhân tạo, sửa hồ sơ bệnh nhân của tài khoản mình. */
public record HoSoCuaToiRequest(
        @NotBlank(message = "{kiemTra.hoTen.batBuoc}")
        @Size(max = 150, message = "{kiemTra.hoTen.toiDa}")
        String hoTen,

        @NotNull(message = "{kiemTra.ngaySinh.batBuoc}")
        @PastOrPresent(message = "{kiemTra.ngaySinh.tuongLai}")
        LocalDate ngaySinh,

        GioiTinh gioiTinh,

        @NotBlank(message = "{kiemTra.soDienThoai.batBuoc}")
        @Pattern(regexp = "^0\\d{9}$", message = "{kiemTra.soDienThoai.dinhDang}")
        String soDienThoai,

        /** Để trống: không đổi. Hồ sơ đã có thì chỉ thêm được khi hồ sơ chưa có CCCD, không đổi được số đã ghi. */
        @Pattern(regexp = "^(\\d{12})?$", message = "{kiemTra.cccd.dinhDang}")
        String cccd,

        @Size(max = 500, message = "{kiemTra.diaChi.toiDa}")
        String diaChi,

        @Size(max = 15, message = "{kiemTra.soBaoHiemYTe.toiDa}")
        String soBaoHiemYTe,

        @Size(max = 5000, message = "{kiemTra.tienSuBenhLy.toiDa}")
        String tienSuBenhLy) {
}
