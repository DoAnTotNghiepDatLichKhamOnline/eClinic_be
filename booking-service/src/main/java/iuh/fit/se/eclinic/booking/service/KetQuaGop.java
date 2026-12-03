package iuh.fit.se.eclinic.booking.service;

/** Lần sửa hồ sơ bệnh nhân có gộp hồ sơ trùng CCCD không. */
public enum KetQuaGop {
    /** Sửa bình thường: số CCCD (nếu có) chưa thuộc hồ sơ nào khác. */
    KHONG_GOP("thanhCong.capNhatHoSoBenhNhan"),
    /** Số CCCD thuộc hồ sơ khác: đã gộp hồ sơ vừa sửa vào hồ sơ đó. */
    DA_GOP("thanhCong.gopHoSoBenhNhan"),
    /** Số CCCD thuộc hồ sơ của tài khoản khác: đã lưu phần còn lại, yêu cầu gộp chờ quản trị viên duyệt. */
    CHO_DUYET("thanhCong.choDuyetGopHoSoBenhNhan");

    private final String thongDiep;

    KetQuaGop(String thongDiep) {
        this.thongDiep = thongDiep;
    }

    /** Khoá thông điệp thành công trả cho người sửa. */
    public String thongDiep() {
        return thongDiep;
    }
}
