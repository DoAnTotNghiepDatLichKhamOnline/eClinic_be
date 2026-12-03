-- =====================================================================
-- Gộp hồ sơ bệnh nhân trùng CCCD (DOANTOTNGH-30, phase 3)
--  * Đặt lịch nhận diện bằng SĐT + họ tên + ngày sinh nên 1 người có thể có nhiều hồ sơ. Khi bác sĩ / quản trị viên ghi
--    1 số CCCD mà hồ sơ khác đã có, 2 hồ sơ là 1 người: hồ sơ đang giữ CCCD (hồ sơ giữ) ở lại, hồ sơ vừa sửa (hồ sơ bị
--    gộp, chưa có CCCD) chuyển hết lịch hẹn, bệnh án, SĐT, người thân đã lưu sang hồ sơ giữ rồi bị xoá.
--  * gop_ho_so_benh_nhan có 3 vai trò:
--      - nhật ký: mỗi lần gộp 1 dòng DA_GOP, kèm ảnh chụp JSON 2 hồ sơ trước khi gộp;
--      - bí danh: mã người bệnh và token QR của hồ sơ bị gộp (UNIQUE) trỏ về hồ sơ giữ, để mã / QR cũ vẫn mở được;
--      - hàng chờ: 2 hồ sơ thuộc 2 tài khoản khác nhau thì không gộp ngay, mà thêm 1 dòng CHO_DUYET để quản trị viên
--        duyệt (DA_GOP) hoặc từ chối (TU_CHOI). Hồ sơ bị gộp vào nơi khác thì các yêu cầu khác của nó thành DA_HUY.
--  * Chỉ hồ sơ chưa có CCCD mới bị xoá, mà hồ sơ giữ luôn có CCCD, nên id_ho_so_giu không bao giờ trỏ vào hồ sơ đã xoá
--    (có FK). id_ho_so_bi_gop không có FK vì hồ sơ đó bị xoá khi gộp.
--  * Thứ tự khoá khi gộp giữ như lúc đặt lịch: khoa_so_dien_thoai (SĐT tăng dần) -> hồ sơ (id nhỏ trước) -> dòng
--    gop_ho_so_benh_nhan.
-- =====================================================================
CREATE TABLE gop_ho_so_benh_nhan
(
    id_gop_ho_so               BIGINT       NOT NULL AUTO_INCREMENT,
    trang_thai                 VARCHAR(20)  NOT NULL COMMENT 'CHO_DUYET | DA_GOP | TU_CHOI | DA_HUY',
    id_ho_so_giu               BIGINT       NOT NULL COMMENT 'hồ sơ đang giữ số CCCD, ở lại sau khi gộp',
    id_ho_so_bi_gop            BIGINT       NOT NULL COMMENT 'hồ sơ chưa có CCCD, bị xoá khi gộp (không có FK)',
    cccd                       VARCHAR(12)  NOT NULL COMMENT 'số CCCD bác sĩ / quản trị viên nhập cho hồ sơ bị gộp',
    ma_nguoi_benh_bi_gop       VARCHAR(12)  NULL COMMENT 'mã người bệnh của hồ sơ bị gộp, bí danh của hồ sơ giữ; ghi lúc gộp',
    ma_token_nguoi_benh_bi_gop VARCHAR(64)  NULL COMMENT 'token QR của hồ sơ bị gộp, bí danh của hồ sơ giữ; ghi lúc gộp',
    du_lieu_truoc_gop          TEXT         NULL COMMENT 'ảnh chụp JSON 2 hồ sơ ngay trước khi gộp',
    loai_nguoi_yeu_cau         VARCHAR(20)  NOT NULL COMMENT 'BAC_SI | QUAN_TRI_VIEN: ai nhập số CCCD',
    id_tai_khoan_yeu_cau       BIGINT       NOT NULL COMMENT 'tài khoản đã nhập số CCCD',
    id_lich_hen                BIGINT       NULL COMMENT 'lịch hẹn bác sĩ đang khám lúc nhập số CCCD; NULL khi quản trị viên sửa',
    id_tai_khoan_xu_ly         BIGINT       NULL COMMENT 'quản trị viên đã duyệt / từ chối yêu cầu',
    ly_do_tu_choi              VARCHAR(500) NULL COMMENT 'lý do quản trị viên từ chối (không bắt buộc)',
    ngay_tao                   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'lúc nhập số CCCD',
    ngay_xu_ly                 DATETIME(6)  NULL COMMENT 'lúc gộp, từ chối hoặc huỷ',
    CONSTRAINT pk_gop_ho_so_benh_nhan PRIMARY KEY (id_gop_ho_so),
    CONSTRAINT uk_gop_ho_so_ma_nguoi_benh UNIQUE (ma_nguoi_benh_bi_gop),
    CONSTRAINT uk_gop_ho_so_ma_token UNIQUE (ma_token_nguoi_benh_bi_gop),
    CONSTRAINT fk_gop_ho_so_giu FOREIGN KEY (id_ho_so_giu) REFERENCES ho_so_benh_nhan (id_ho_so_benh_nhan),
    CONSTRAINT fk_gop_ho_so_tai_khoan_yeu_cau FOREIGN KEY (id_tai_khoan_yeu_cau) REFERENCES tai_khoan (id_tai_khoan),
    CONSTRAINT fk_gop_ho_so_lich_hen FOREIGN KEY (id_lich_hen) REFERENCES lich_hen (id_lich_hen),
    CONSTRAINT fk_gop_ho_so_tai_khoan_xu_ly FOREIGN KEY (id_tai_khoan_xu_ly) REFERENCES tai_khoan (id_tai_khoan),
    CONSTRAINT ck_gop_ho_so_trang_thai CHECK (trang_thai IN ('CHO_DUYET', 'DA_GOP', 'TU_CHOI', 'DA_HUY')),
    CONSTRAINT ck_gop_ho_so_loai_nguoi_yeu_cau CHECK (loai_nguoi_yeu_cau IN ('BAC_SI', 'QUAN_TRI_VIEN')),
    -- Dòng đã gộp luôn mang đủ bí danh và ảnh chụp
    CONSTRAINT ck_gop_ho_so_da_gop CHECK (trang_thai <> 'DA_GOP' OR (ma_nguoi_benh_bi_gop IS NOT NULL
        AND ma_token_nguoi_benh_bi_gop IS NOT NULL AND du_lieu_truoc_gop IS NOT NULL AND ngay_xu_ly IS NOT NULL)),
    -- Yêu cầu còn chờ của 1 hồ sơ (cổng hoàn thành khám, huỷ khi hồ sơ bị gộp nơi khác)
    INDEX idx_gop_ho_so_bi_gop_trang_thai (id_ho_so_bi_gop, trang_thai),
    -- Hàng chờ của quản trị viên, cũ nhất trước
    INDEX idx_gop_ho_so_trang_thai_ngay_tao (trang_thai, ngay_tao),
    INDEX idx_gop_ho_so_giu (id_ho_so_giu)
) COMMENT = 'gộp hồ sơ bệnh nhân trùng CCCD: nhật ký, bí danh mã cũ, hàng chờ quản trị viên duyệt';
