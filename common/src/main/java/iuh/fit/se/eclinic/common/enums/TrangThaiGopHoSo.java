package iuh.fit.se.eclinic.common.enums;

/** Trạng thái 1 dòng gộp hồ sơ bệnh nhân trùng CCCD (gop_ho_so_benh_nhan). */
public enum TrangThaiGopHoSo {
    /** 2 hồ sơ thuộc 2 tài khoản khác nhau: chờ quản trị viên duyệt. */
    CHO_DUYET,
    /** Đã gộp: dòng này là nhật ký và bí danh mã cũ của hồ sơ bị gộp. */
    DA_GOP,
    /** Quản trị viên từ chối gộp; 2 hồ sơ giữ nguyên. */
    TU_CHOI,
    /** Hồ sơ bị gộp đã gộp vào hồ sơ khác nên yêu cầu này không còn ý nghĩa. */
    DA_HUY
}
