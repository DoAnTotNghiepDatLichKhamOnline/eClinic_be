-- =====================================================================
-- Kiểm duyệt và theo dõi xử lý đánh giá (DOANTOTNGH-36, phase 6)
--  * Trạng thái hiện tại nằm ở các cột danh_gia_* mới của lich_hen, ghi bằng câu UPDATE riêng như đánh giá (V37): không
--    tăng version, không đổi ngay_cap_nhat của lịch hẹn, không bao giờ sửa danh_gia_so_sao / danh_gia_nhan_xet.
--  * Đánh giá đã ẩn (danh_gia_da_an) không tính vào điểm và số đánh giá công khai của bác sĩ, danh sách và tổng quan đánh
--    giá của bác sĩ, tổng quan trang bác sĩ. Quản trị viên vẫn thấy; bệnh nhân viết đánh giá vẫn thấy đánh giá của mình.
--  * Hiện lại xoá 3 cột lý do / người / lúc ẩn; lịch sử giữ mọi bước.
--  * Theo dõi xử lý chỉ cho đánh giá 1-2 sao. danh_gia_trang_thai_theo_doi NULL = CHUA_XU_LY (không cần backfill).
--  * Lịch sử: lich_su_thay_doi với loai = 'DANH_GIA', hanh_dong AN | HIEN_LAI | THEO_DOI.
-- =====================================================================
ALTER TABLE lich_hen
    ADD COLUMN danh_gia_da_an               BOOLEAN       NOT NULL DEFAULT FALSE COMMENT 'quản trị viên đã ẩn đánh giá khỏi trang công khai và trang bác sĩ' AFTER danh_gia_ngay_cap_nhat,
    ADD COLUMN danh_gia_ly_do_an            VARCHAR(500)  NULL COMMENT 'lý do ẩn; chỉ khi danh_gia_da_an' AFTER danh_gia_da_an,
    ADD COLUMN danh_gia_id_quan_tri_an      BIGINT        NULL COMMENT 'quản trị viên đã ẩn; chỉ khi danh_gia_da_an' AFTER danh_gia_ly_do_an,
    ADD COLUMN danh_gia_an_luc              DATETIME(6)   NULL COMMENT 'lúc ẩn; chỉ khi danh_gia_da_an' AFTER danh_gia_id_quan_tri_an,
    ADD COLUMN danh_gia_trang_thai_theo_doi VARCHAR(20)   NULL COMMENT 'đánh giá 1-2 sao: CHUA_XU_LY | DA_LIEN_HE | DA_XU_LY; NULL = CHUA_XU_LY' AFTER danh_gia_an_luc,
    ADD COLUMN danh_gia_ghi_chu_noi_bo      VARCHAR(1000) NULL COMMENT 'ghi chú nội bộ của quản trị viên; không gửi cho bệnh nhân hay bác sĩ' AFTER danh_gia_trang_thai_theo_doi,
    ADD COLUMN danh_gia_id_quan_tri_theo_doi BIGINT       NULL COMMENT 'quản trị viên cập nhật theo dõi gần nhất' AFTER danh_gia_ghi_chu_noi_bo,
    ADD COLUMN danh_gia_theo_doi_luc        DATETIME(6)   NULL COMMENT 'lúc cập nhật theo dõi gần nhất' AFTER danh_gia_id_quan_tri_theo_doi,
    ADD CONSTRAINT fk_lich_hen_danh_gia_quan_tri_an FOREIGN KEY (danh_gia_id_quan_tri_an) REFERENCES quan_tri_vien (id_quan_tri_vien),
    ADD CONSTRAINT fk_lich_hen_danh_gia_quan_tri_theo_doi FOREIGN KEY (danh_gia_id_quan_tri_theo_doi) REFERENCES quan_tri_vien (id_quan_tri_vien),
    ADD CONSTRAINT ck_lich_hen_danh_gia_trang_thai_theo_doi CHECK (danh_gia_trang_thai_theo_doi IN ('CHUA_XU_LY', 'DA_LIEN_HE', 'DA_XU_LY')),
    ADD CONSTRAINT ck_lich_hen_danh_gia_an CHECK (danh_gia_da_an = FALSE
        OR (danh_gia_so_sao IS NOT NULL AND danh_gia_ly_do_an IS NOT NULL AND danh_gia_id_quan_tri_an IS NOT NULL
            AND danh_gia_an_luc IS NOT NULL));

ALTER TABLE lich_su_thay_doi
    MODIFY COLUMN loai VARCHAR(20) NOT NULL COMMENT 'LICH_HEN | CA_LAM_VIEC | CAU_HINH | BENH_AN | DANH_GIA',
    MODIFY COLUMN hanh_dong VARCHAR(20) NULL COMMENT 'LICH_HEN: DAT_LICH | DOI_LICH | HUY | CA_BI_HUY | DOI_BAC_SI | CA_THAY_DOI; CA_LAM_VIEC: TAO | SUA | HUY; DANH_GIA: AN | HIEN_LAI | THEO_DOI';

ALTER TABLE lich_su_thay_doi
    DROP CHECK ck_lich_su_thay_doi_loai,
    ADD CONSTRAINT ck_lich_su_thay_doi_loai CHECK (loai IN ('LICH_HEN', 'CA_LAM_VIEC', 'CAU_HINH', 'BENH_AN', 'DANH_GIA'));

-- DANH_GIA: id_lich_hen = đánh giá (lịch hẹn), id_quan_tri_vien = người làm; ly_do = lý do ẩn / hiện lại (bắt buộc) hoặc
-- ghi chú nội bộ khi THEO_DOI; gia_tri_truoc / gia_tri_sau = trạng thái theo dõi trước / sau khi THEO_DOI.
ALTER TABLE lich_su_thay_doi
    ADD CONSTRAINT ck_lich_su_thay_doi_danh_gia CHECK (loai <> 'DANH_GIA'
        OR (id_lich_hen IS NOT NULL AND hanh_dong IS NOT NULL AND id_quan_tri_vien IS NOT NULL
            AND (hanh_dong = 'THEO_DOI' OR ly_do IS NOT NULL)));
