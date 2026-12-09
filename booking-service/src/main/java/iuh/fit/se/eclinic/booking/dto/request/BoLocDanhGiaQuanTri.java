package iuh.fit.se.eclinic.booking.dto.request;

import java.time.LocalDate;

import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;

/**
 * Bộ lọc chung của danh sách đánh giá và tổng quan đánh giá cho quản trị viên; mọi trường đều tuỳ chọn (null = không
 * lọc). {@code tuNgay} / {@code denNgay} là ngày gửi đánh giá, tính cả 2 đầu. {@code tuKhoa} tìm trong nhận xét, tên
 * bệnh nhân và mã tra cứu lịch hẹn. {@code daAn}: true = chỉ đánh giá đã ẩn, false = chỉ đánh giá đang hiển thị.
 * {@code trangThaiTheoDoi} luôn kéo theo chỉ đánh giá 1-2 sao (CHUA_XU_LY tính cả đánh giá chưa ai cập nhật).
 */
public record BoLocDanhGiaQuanTri(Long idBacSi, Long idChuyenKhoa, LocalDate tuNgay, LocalDate denNgay,
        String tuKhoa, Boolean daAn, TrangThaiTheoDoiDanhGia trangThaiTheoDoi) {
}
