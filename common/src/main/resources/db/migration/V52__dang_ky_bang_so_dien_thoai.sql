-- =====================================================================
-- Đăng ký bằng SĐT, tự liên kết hồ sơ theo SĐT (DOANTOTNGH-30, phase 5)
--  * tai_khoan.email thành không bắt buộc: bệnh nhân đăng ký bằng SĐT (bắt buộc), email chỉ để đặt lại mật khẩu. Tài khoản
--    không email được kích hoạt ngay. uk_tai_khoan_email giữ nguyên vì UNIQUE của MySQL cho phép nhiều NULL.
--  * tai_khoan.ngay_sinh: ngày sinh khai lúc đăng ký (chưa kiểm chứng, như cccd_dang_ky). booking-service so họ tên + ngày
--    sinh của tài khoản với hồ sơ cùng SĐT để tự liên kết; trước khi có hồ sơ thì không có chỗ nào khác giữ ngày sinh.
--  * doi_chieu_so_dien_thoai_tai_khoan: đánh dấu tài khoản đã qua lượt đối chiếu SĐT (liên kết hồ sơ / lưu người thân) của
--    booking-service. Lượt đó chỉ chạy 1 lần cho mỗi tài khoản: không khoá SĐT ở mọi lần đọc, không thêm lại người thân
--    người dùng đã xoá. Bảng không ánh xạ entity (chỉ ghi bằng câu native trong SoDienThoaiHoSoRepository).
--  * Tài khoản đã có trước phase này được đánh dấu sẵn: lượt đối chiếu chỉ áp dụng cho tài khoản tạo từ nay (và tài khoản
--    Google chưa có SĐT, khi lần đầu có SĐT).
--  * ck_gop_ho_so_loai_nguoi_yeu_cau thêm TAI_KHOAN: bệnh nhân tự nhập CCCD ở hồ sơ của mình mà số đó thuộc hồ sơ khác
--    thì chỉ gửi yêu cầu gộp chờ quản trị viên duyệt (số tự khai chưa được kiểm chứng, không tự gộp).
-- =====================================================================
ALTER TABLE tai_khoan
    MODIFY email VARCHAR(255) NULL COMMENT 'NULL: tài khoản chỉ đăng ký bằng SĐT',
    ADD COLUMN ngay_sinh DATE NULL COMMENT 'ngày sinh khai lúc đăng ký (chưa kiểm chứng), dùng để liên kết hồ sơ theo SĐT'
        AFTER so_dien_thoai;

CREATE TABLE doi_chieu_so_dien_thoai_tai_khoan
(
    id_tai_khoan   BIGINT      NOT NULL,
    so_dien_thoai  VARCHAR(20) NOT NULL COMMENT 'SĐT của tài khoản lúc đối chiếu',
    ngay_doi_chieu DATETIME    NOT NULL COMMENT 'lúc chạy lượt đối chiếu (hoặc lúc migration đánh dấu sẵn)',
    CONSTRAINT pk_doi_chieu_so_dien_thoai_tai_khoan PRIMARY KEY (id_tai_khoan),
    CONSTRAINT fk_doi_chieu_sdt_tai_khoan FOREIGN KEY (id_tai_khoan) REFERENCES tai_khoan (id_tai_khoan)
        ON DELETE CASCADE
) COMMENT = 'tài khoản đã qua lượt đối chiếu SĐT với hồ sơ bệnh nhân (chạy 1 lần)';

INSERT INTO doi_chieu_so_dien_thoai_tai_khoan (id_tai_khoan, so_dien_thoai, ngay_doi_chieu)
SELECT id_tai_khoan, so_dien_thoai, NOW()
FROM tai_khoan
WHERE so_dien_thoai IS NOT NULL;

ALTER TABLE gop_ho_so_benh_nhan
    DROP CHECK ck_gop_ho_so_loai_nguoi_yeu_cau;

ALTER TABLE gop_ho_so_benh_nhan
    ADD CONSTRAINT ck_gop_ho_so_loai_nguoi_yeu_cau CHECK (loai_nguoi_yeu_cau IN ('BAC_SI', 'QUAN_TRI_VIEN', 'TAI_KHOAN'));
