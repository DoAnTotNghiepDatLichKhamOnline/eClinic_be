package iuh.fit.se.eclinic.booking.dto.response;

import java.util.Map;

/**
 * Tổng quan đánh giá cho quản trị viên theo bộ lọc hiện tại (không lọc mức sao): điểm trung bình (null nếu chưa có đánh
 * giá), số đánh giá, số đánh giá theo từng mức sao 1..5 (đủ 5 khoá), số đánh giá thấp (1-2 sao), số đánh giá đã ẩn và
 * số đánh giá 1-2 sao chưa xử lý. Mọi số đếm gồm cả đánh giá đã ẩn, trừ khi lọc theo hiển thị.
 */
public record TongQuanDanhGiaQuanTriResponse(Double diemTrungBinh, long soDanhGia, Map<Integer, Long> phanBo,
        long soDanhGiaThap, long soDaAn, long soChuaXuLy) {
}
