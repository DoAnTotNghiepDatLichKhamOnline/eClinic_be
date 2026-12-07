package iuh.fit.se.eclinic.booking.dto.request;

import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Trạng thái theo dõi xử lý và ghi chú nội bộ (tuỳ chọn, rỗng = xoá) của 1 đánh giá 1-2 sao. */
public record TheoDoiDanhGiaRequest(
        @NotNull(message = "{kiemTra.trangThaiTheoDoi.batBuoc}")
        TrangThaiTheoDoiDanhGia trangThai,
        @Size(max = 1000, message = "{kiemTra.ghiChuNoiBo.toiDa}")
        String ghiChu) {
}
