-- =====================================================================
-- Bản nháp khám bệnh lưu trên máy chủ (DOANTOTNGH-44, phase 2)
--  * "Lưu tạm" của màn hình khám ghi vào đây thay cho localStorage: đổi máy vẫn mở lại được ca khám đang làm dở.
--  * Mỗi lịch hẹn tối đa 1 bản nháp; id_bac_si = bác sĩ lưu gần nhất. Bác sĩ khác (lịch hẹn đã đổi bác sĩ) không thấy.
--  * du_lieu là JSON form khám do frontend quản lý, backend chỉ kiểm tra là object JSON và không quá 200.000 ký tự.
--  * phien_ban_nen = ho_so_benh_an.phien_ban lúc lưu (NULL khi chưa có hồ sơ bệnh án); lưu tạm bị từ chối khi lệch.
--  * Xoá khi ghi nhận / sửa hồ sơ bệnh án (cùng transaction), khi bác sĩ bỏ bản nháp, khi mở ca khám không ghi được nữa.
-- =====================================================================
CREATE TABLE ban_nhap_kham
(
    id_ban_nhap_kham BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'khoá chính',
    id_lich_hen      BIGINT      NOT NULL COMMENT 'lịch hẹn của ca khám; mỗi lịch hẹn tối đa 1 bản nháp',
    id_bac_si        BIGINT      NOT NULL COMMENT 'bác sĩ lưu bản nháp gần nhất',
    phien_ban_nen    INT         NULL COMMENT 'ho_so_benh_an.phien_ban lúc lưu; NULL = chưa có hồ sơ bệnh án',
    du_lieu          MEDIUMTEXT  NOT NULL COMMENT 'JSON form khám do frontend quản lý',
    ngay_tao         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT 'lần lưu tạm đầu tiên',
    ngay_cap_nhat    DATETIME(6) NOT NULL COMMENT 'lần lưu tạm gần nhất',
    CONSTRAINT pk_ban_nhap_kham PRIMARY KEY (id_ban_nhap_kham),
    CONSTRAINT uk_ban_nhap_kham_lich_hen UNIQUE (id_lich_hen),
    CONSTRAINT fk_ban_nhap_kham_lich_hen FOREIGN KEY (id_lich_hen) REFERENCES lich_hen (id_lich_hen),
    CONSTRAINT fk_ban_nhap_kham_bac_si FOREIGN KEY (id_bac_si) REFERENCES bac_si (id_bac_si)
);
