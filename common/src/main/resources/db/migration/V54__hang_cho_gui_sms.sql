-- Hỗ trợ SMS song song với email trong outbox và hàng đợi notification-service.
ALTER TABLE hang_cho_gui
    ADD COLUMN so_dien_thoai_nhan VARCHAR(20) NULL COMMENT 'Số điện thoại nhận SMS';

ALTER TABLE hang_cho_gui
    MODIFY COLUMN hang VARCHAR(20) NOT NULL COMMENT 'SU_KIEN: outbox; EMAIL_GUI: hàng đợi email; SMS_GUI: hàng đợi SMS';

ALTER TABLE hang_cho_gui
    DROP CHECK ck_hang_cho_gui_hang,
    ADD CONSTRAINT ck_hang_cho_gui_hang CHECK (hang IN ('SU_KIEN', 'EMAIL_GUI', 'SMS_GUI'));

ALTER TABLE hang_cho_gui
    ADD CONSTRAINT ck_hang_cho_gui_sms CHECK (hang <> 'SMS_GUI' OR
        (ma_nguon IS NOT NULL AND so_dien_thoai_nhan IS NOT NULL AND ngon_ngu IS NOT NULL AND khoa_mau IS NOT NULL
         AND trang_thai IS NOT NULL AND lan_thu_ke_tiep IS NOT NULL));

