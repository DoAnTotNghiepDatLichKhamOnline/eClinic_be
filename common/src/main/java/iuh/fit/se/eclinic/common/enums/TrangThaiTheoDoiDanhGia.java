package iuh.fit.se.eclinic.common.enums;

/** Trạng thái theo dõi xử lý 1 đánh giá 1-2 sao (lich_hen.danh_gia_trang_thai_theo_doi; NULL = CHUA_XU_LY). */
public enum TrangThaiTheoDoiDanhGia {
    /** Chưa ai xử lý. */
    CHUA_XU_LY,
    /** Đã liên hệ bệnh nhân, đang xử lý. */
    DA_LIEN_HE,
    /** Đã xử lý xong. */
    DA_XU_LY
}
