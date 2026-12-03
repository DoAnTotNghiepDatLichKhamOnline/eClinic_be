-- =====================================================================
-- Khoá đặt lịch theo SĐT (DOANTOTNGH-30, phase 2)
--  * Đặt lịch nay nhận diện hồ sơ bằng SĐT + họ tên + ngày sinh, không còn CCCD. Hồ sơ không còn UNIQUE theo CCCD nên
--    không gì chặn 2 lần đặt cùng lúc (khác khung giờ) cùng tạo 2 hồ sơ cho 1 người.
--  * khoa_so_dien_thoai: mỗi SĐT 1 dòng làm khoá dòng. Sau khi khoá lượt khám, lần đặt upsert 1 dòng cho mỗi SĐT dùng để
--    tra hồ sơ (theo thứ tự tăng dần); INSERT ... ON DUPLICATE KEY UPDATE giữ khoá ghi trên dòng tới khi commit, nên các
--    lần đặt có chung SĐT chạy lần lượt. Việc đếm giới hạn số lịch theo SĐT cũng nhờ đó mà chính xác.
--  * Thứ tự khoá luôn là: lượt khám -> SĐT -> hồ sơ.
--  * Dòng không bao giờ bị xoá; bảng không ánh xạ entity nào (chỉ ghi bằng câu native trong SoDienThoaiHoSoRepository).
--  * Bỏ ck_ho_so_benh_nhan_dinh_danh (V7: phải có cccd hoặc khoa_nhan_dien): hồ sơ tạo lúc đặt lịch nay không có cả 2,
--    CCCD do bác sĩ ghi sau. UNIQUE của cccd và khoa_nhan_dien vẫn giữ.
--  * ck_lich_hen_giam_ho (V40) không còn bắt buộc giam_ho_cccd: người giám hộ khai lúc đặt lịch không có CCCD. Vẫn là
--    "không có người giám hộ" (mọi cột NULL) hoặc đủ họ tên, quan hệ, SĐT.
-- =====================================================================
ALTER TABLE ho_so_benh_nhan
    DROP CHECK ck_ho_so_benh_nhan_dinh_danh;

ALTER TABLE lich_hen
    DROP CHECK ck_lich_hen_giam_ho;

ALTER TABLE lich_hen
    ADD CONSTRAINT ck_lich_hen_giam_ho CHECK (
        (giam_ho_ho_ten IS NULL AND giam_ho_quan_he IS NULL AND giam_ho_so_dien_thoai IS NULL AND giam_ho_cccd IS NULL)
        OR (giam_ho_ho_ten IS NOT NULL AND giam_ho_quan_he IS NOT NULL AND giam_ho_so_dien_thoai IS NOT NULL));

CREATE TABLE khoa_so_dien_thoai
(
    so_dien_thoai VARCHAR(20) NOT NULL COMMENT 'SĐT dùng để tra hồ sơ lúc đặt lịch',
    lan_khoa_cuoi DATETIME(6) NOT NULL COMMENT 'lần gần nhất 1 lần đặt lịch khoá SĐT này',
    CONSTRAINT pk_khoa_so_dien_thoai PRIMARY KEY (so_dien_thoai)
) COMMENT = 'khoá dòng theo SĐT để các lần đặt lịch cùng SĐT chạy lần lượt';
