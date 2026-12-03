-- =====================================================================
-- Mã người bệnh, danh sách SĐT của hồ sơ và mã lượt khám (DOANTOTNGH-30, phase 1)
--  * ho_so_benh_nhan.ma_nguoi_benh: mã cố định, duy nhất của mỗi người bệnh ("mã người bệnh"), dạng BN + 8 ký tự trong
--    bảng chữ 23456789ABCDEFGHJKLMNPQRSTUVWXYZ (bỏ 0/1/I/O), vd BN7KQ4M9XA. Hồ sơ mới: mã ngẫu nhiên (MaNguoiBenh, Java).
--    Hồ sơ có sẵn: x = (id * 25214903917 + 11) mod 2^40 viết thành 8 chữ số cơ số 32. 25214903917 lẻ nên đây là song ánh
--    trên [0, 2^40): mã các hồ sơ có sẵn khác nhau chắc chắn, migration không thể hỏng giữa chừng vì trùng mã.
--  * ho_so_benh_nhan.ma_token_nguoi_benh: chuỗi ngẫu nhiên 256 bit (base64url, 43 ký tự) cho link/QR hồ sơ người bệnh,
--    như ma_token_phieu_kham.
--  * lich_hen.ma_luot_kham: mã của 1 lượt khám đã xong, dạng LK-<ngày khám yyyyMMdd>-<6 chữ số>, 6 chữ số =
--    (id lịch hẹn * 382919) mod 10^6 (MaLuotKham, Java, cùng công thức). NULL = chưa khám xong. Gán cho mọi lịch hẹn
--    DA_HOAN_THANH có sẵn.
--  * lich_hen.co_bao_hiem_y_te: bệnh nhân khai có BHYT lúc đặt lịch. Lịch hẹn có sẵn: TRUE khi hồ sơ có số BHYT.
--  * so_dien_thoai_ho_so: mọi SĐT đã dùng cho 1 hồ sơ (1 hồ sơ nhiều SĐT, 1 SĐT nhiều hồ sơ trong 1 gia đình).
--    ho_so_benh_nhan.so_dien_thoai vẫn là SĐT liên hệ chính. Điền sẵn từ SĐT của hồ sơ và SĐT liên hệ (người giám hộ khi
--    có) của các lịch hẹn đã đối chiếu được (can_doi_chieu = FALSE); lan_dung_cuoi = lần dùng gần nhất.
--  MySQL tự commit từng câu DDL nên phần phụ thuộc dữ liệu chạy trước các ràng buộc.
-- =====================================================================
ALTER TABLE ho_so_benh_nhan
    ADD COLUMN ma_nguoi_benh       VARCHAR(12) NULL COMMENT 'mã người bệnh cố định, vd BN7KQ4M9XA' AFTER id_tai_khoan,
    ADD COLUMN ma_token_nguoi_benh VARCHAR(64) NULL COMMENT 'chuỗi ngẫu nhiên cho link/QR hồ sơ người bệnh' AFTER ma_nguoi_benh;

CREATE TEMPORARY TABLE ma_nguoi_benh_tam
(
    id BIGINT NOT NULL PRIMARY KEY,
    x  BIGINT NOT NULL
);

INSERT INTO ma_nguoi_benh_tam (id, x)
SELECT id_ho_so_benh_nhan, MOD(id_ho_so_benh_nhan * 25214903917 + 11, 1099511627776)
FROM ho_so_benh_nhan;

UPDATE ho_so_benh_nhan h
    JOIN ma_nguoi_benh_tam t ON t.id = h.id_ho_so_benh_nhan
SET h.ma_nguoi_benh = CONCAT('BN',
        SUBSTRING('23456789ABCDEFGHJKLMNPQRSTUVWXYZ', ((t.x >> 35) & 31) + 1, 1),
        SUBSTRING('23456789ABCDEFGHJKLMNPQRSTUVWXYZ', ((t.x >> 30) & 31) + 1, 1),
        SUBSTRING('23456789ABCDEFGHJKLMNPQRSTUVWXYZ', ((t.x >> 25) & 31) + 1, 1),
        SUBSTRING('23456789ABCDEFGHJKLMNPQRSTUVWXYZ', ((t.x >> 20) & 31) + 1, 1),
        SUBSTRING('23456789ABCDEFGHJKLMNPQRSTUVWXYZ', ((t.x >> 15) & 31) + 1, 1),
        SUBSTRING('23456789ABCDEFGHJKLMNPQRSTUVWXYZ', ((t.x >> 10) & 31) + 1, 1),
        SUBSTRING('23456789ABCDEFGHJKLMNPQRSTUVWXYZ', ((t.x >> 5) & 31) + 1, 1),
        SUBSTRING('23456789ABCDEFGHJKLMNPQRSTUVWXYZ', (t.x & 31) + 1, 1));

DROP TEMPORARY TABLE ma_nguoi_benh_tam;

UPDATE ho_so_benh_nhan
SET ma_token_nguoi_benh = REPLACE(REPLACE(REPLACE(TO_BASE64(RANDOM_BYTES(32)), '+', '-'), '/', '_'), '=', '');

ALTER TABLE ho_so_benh_nhan
    MODIFY COLUMN ma_nguoi_benh       VARCHAR(12) NOT NULL COMMENT 'mã người bệnh cố định, vd BN7KQ4M9XA',
    MODIFY COLUMN ma_token_nguoi_benh VARCHAR(64) NOT NULL COMMENT 'chuỗi ngẫu nhiên cho link/QR hồ sơ người bệnh',
    ADD CONSTRAINT uk_ho_so_benh_nhan_ma_nguoi_benh UNIQUE (ma_nguoi_benh),
    ADD CONSTRAINT uk_ho_so_benh_nhan_ma_token_nguoi_benh UNIQUE (ma_token_nguoi_benh);

ALTER TABLE lich_hen
    ADD COLUMN ma_luot_kham     VARCHAR(20) NULL COMMENT 'mã lượt khám, vd LK-20261005-382919; NULL = chưa khám xong' AFTER ma_tra_cuu,
    ADD COLUMN co_bao_hiem_y_te BOOLEAN     NOT NULL DEFAULT FALSE COMMENT 'bệnh nhân khai có BHYT lúc đặt lịch' AFTER ma_luot_kham;

UPDATE lich_hen l
    JOIN khung_gio_kham k ON k.id_khung_gio = l.id_khung_gio
SET l.ma_luot_kham = CONCAT('LK-', DATE_FORMAT(k.gio_bat_dau, '%Y%m%d'), '-',
                            LPAD(MOD(l.id_lich_hen * 382919, 1000000), 6, '0'))
WHERE l.trang_thai = 'DA_HOAN_THANH';

UPDATE lich_hen l
    JOIN ho_so_benh_nhan h ON h.id_ho_so_benh_nhan = l.id_ho_so_benh_nhan
SET l.co_bao_hiem_y_te = TRUE
WHERE h.so_bao_hiem_y_te IS NOT NULL
  AND TRIM(h.so_bao_hiem_y_te) <> '';

-- MySQL cho nhiều dòng NULL trong cột UNIQUE (lịch hẹn chưa khám xong)
ALTER TABLE lich_hen
    ADD CONSTRAINT uk_lich_hen_ma_luot_kham UNIQUE (ma_luot_kham);

CREATE TABLE so_dien_thoai_ho_so
(
    id_so_dien_thoai_ho_so BIGINT      NOT NULL AUTO_INCREMENT,
    id_ho_so_benh_nhan     BIGINT      NOT NULL,
    so_dien_thoai          VARCHAR(20) NOT NULL,
    lan_dung_cuoi          DATETIME(6) NOT NULL COMMENT 'lần gần nhất SĐT được dùng cho hồ sơ (đặt lịch, sửa hồ sơ)',
    ngay_tao               DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_so_dien_thoai_ho_so PRIMARY KEY (id_so_dien_thoai_ho_so),
    -- Thứ tự (SĐT, hồ sơ): index này cũng dùng để tìm hồ sơ theo SĐT lúc đặt lịch
    CONSTRAINT uk_so_dien_thoai_ho_so UNIQUE (so_dien_thoai, id_ho_so_benh_nhan),
    CONSTRAINT fk_so_dien_thoai_ho_so_ho_so FOREIGN KEY (id_ho_so_benh_nhan) REFERENCES ho_so_benh_nhan (id_ho_so_benh_nhan)
);

INSERT INTO so_dien_thoai_ho_so (id_ho_so_benh_nhan, so_dien_thoai, lan_dung_cuoi, ngay_tao)
SELECT nguon.id_ho_so_benh_nhan, nguon.so_dien_thoai, MAX(nguon.luc), MIN(nguon.luc)
FROM (SELECT id_ho_so_benh_nhan, TRIM(so_dien_thoai) AS so_dien_thoai, ngay_tao AS luc
      FROM ho_so_benh_nhan
      WHERE TRIM(so_dien_thoai) <> ''
      UNION ALL
      SELECT id_ho_so_benh_nhan, TRIM(so_dien_thoai_lien_he), ngay_tao
      FROM lich_hen
      WHERE so_dien_thoai_lien_he IS NOT NULL
        AND TRIM(so_dien_thoai_lien_he) <> ''
        AND can_doi_chieu = FALSE) nguon
GROUP BY nguon.id_ho_so_benh_nhan, nguon.so_dien_thoai;
