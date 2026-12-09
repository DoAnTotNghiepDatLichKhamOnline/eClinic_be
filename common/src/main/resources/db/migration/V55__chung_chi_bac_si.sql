-- =====================================================================
-- Chứng chỉ / văn bằng của bác sĩ dạng danh sách chữ (DOANTOTNGH-36, phase 2)
--  * chung_chi, chung_chi_en: mỗi dòng 1 ý như giai_thuong (V28). API trả về dạng mảng, giới hạn như các danh sách khác
--    của hồ sơ (GioiHanHoSoBacSi).
--  * Chỉ quản trị viên sửa, như giấy phép hành nghề: đây là thông tin đã thẩm định. Bác sĩ chỉ xem trong hồ sơ của mình.
--  * Hiện công khai trên trang chi tiết bác sĩ.
--  * Ảnh chứng chỉ (anh_bac_si.loai = 'CHUNG_CHI') vẫn giữ làm bằng chứng; cột này là danh sách chữ, dịch được.
-- =====================================================================
ALTER TABLE bac_si
    ADD COLUMN chung_chi    TEXT NULL COMMENT 'mỗi dòng 1 ý' AFTER cong_trinh_nghien_cuu_en,
    ADD COLUMN chung_chi_en TEXT NULL COMMENT 'mỗi dòng 1 ý' AFTER chung_chi;
