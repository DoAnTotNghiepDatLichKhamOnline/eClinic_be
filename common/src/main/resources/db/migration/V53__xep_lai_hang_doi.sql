-- =====================================================================
-- Đưa bệnh nhân vắng mặt lại hàng đợi (DOANTOTNGH-34, phase 3)
--  * lich_hen.xep_lai_luc: lúc bác sĩ đưa bệnh nhân đang VANG_MAT về lại CHO_KHAM trong ngày khám. Chỉ khác NULL khi
--    bệnh nhân đang chờ theo lượt xếp lại: gọi vào khám hoặc đánh dấu vắng mặt lần nữa thì xoá về NULL, xếp lại lần nữa
--    thì ghi lúc mới.
--  * Hàng đợi chờ khám của ca sắp theo xep_lai_luc (NULL trước), rồi so_thu_tu: người chưa từng xếp lại giữ thứ tự theo
--    số, người được xếp lại đứng sau tất cả, theo thứ tự lúc được xếp lại. Không cần tính max + 1 theo ca nên không phải
--    khoá cả ca.
-- =====================================================================
ALTER TABLE lich_hen
    ADD COLUMN xep_lai_luc DATETIME(6) NULL
        COMMENT 'lúc bác sĩ đưa bệnh nhân vắng mặt lại hàng đợi (xếp sau cùng); null khi không chờ theo lượt xếp lại'
        AFTER goi_luc;
