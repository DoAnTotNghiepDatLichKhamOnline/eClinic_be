-- =====================================================================
-- Chỉ mục cho danh sách "lịch hẹn cần đổi lịch" (DOANTOTNGH-44, phase 3)
--  * timCanDoiLich (trang quản trị lịch làm việc) và câu đếm của nó lọc can_doi_lich = TRUE và trang_thai, nhưng
--    lich_hen chưa có chỉ mục nào trên can_doi_lich nên mỗi lần mở trang là quét toàn bảng (~0,7 s với 228k dòng).
--  * Rất ít lịch hẹn có can_doi_lich = TRUE, nên chỉ mục này chọn lọc cao cho câu đó; câu hàng đợi của bác sĩ vẫn dùng
--    chỉ mục bắt đầu bằng id_bac_si.
-- =====================================================================
CREATE INDEX idx_lich_hen_can_doi_lich_trang_thai ON lich_hen (can_doi_lich, trang_thai);
