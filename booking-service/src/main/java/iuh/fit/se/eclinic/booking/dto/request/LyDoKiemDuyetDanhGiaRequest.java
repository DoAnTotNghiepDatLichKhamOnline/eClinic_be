package iuh.fit.se.eclinic.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Lý do quản trị viên ẩn hoặc hiện lại 1 đánh giá (bắt buộc, ghi vào lịch sử). */
public record LyDoKiemDuyetDanhGiaRequest(
        @NotBlank(message = "{kiemTra.lyDo.batBuoc}")
        @Size(max = 500, message = "{kiemTra.lyDo.toiDa}")
        String lyDo) {
}
