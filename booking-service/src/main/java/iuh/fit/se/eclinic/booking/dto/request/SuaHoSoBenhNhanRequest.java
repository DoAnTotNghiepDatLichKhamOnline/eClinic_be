package iuh.fit.se.eclinic.booking.dto.request;

import java.time.LocalDate;

import iuh.fit.se.eclinic.common.enums.GioiTinh;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Quản trị viên hoặc bác sĩ (hồ sơ bệnh nhân của lịch hẹn mình khám) sửa hồ sơ bệnh nhân sau khi đối chiếu giấy tờ. Số
 * CCCD đã thuộc hồ sơ khác thì 2 hồ sơ được gộp (hoặc gửi quản trị viên duyệt khi cả 2 có tài khoản).
 *
 * @param cccdGiamHo chỉ endpoint của bác sĩ: CCCD người giám hộ trên lịch hẹn, cho trẻ dưới 14 tuổi chưa có CCCD; endpoint
 *                   của quản trị viên bỏ qua
 */
public record SuaHoSoBenhNhanRequest(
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

        @Pattern(regexp = "^(\\d{12})?$", message = "{kiemTra.cccd.dinhDang}")
        String cccd,

        @Size(max = 500, message = "{kiemTra.diaChi.toiDa}")
        String diaChi,

        @Size(max = 15, message = "{kiemTra.soBaoHiemYTe.toiDa}")
        String soBaoHiemYTe,

        @Pattern(regexp = "^(\\d{12})?$", message = "{kiemTra.cccd.dinhDang}")
        String cccdGiamHo) {
}
