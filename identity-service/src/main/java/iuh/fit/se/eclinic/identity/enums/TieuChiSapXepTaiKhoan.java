package iuh.fit.se.eclinic.identity.enums;

/** Cột quản trị viên sắp xếp danh sách tài khoản (GET /api/users?sapXep=). */
public enum TieuChiSapXepTaiKhoan {
    ID("id"),
    HO_TEN("hoTen"),
    EMAIL("email"),
    SO_DIEN_THOAI("soDienThoai"),
    NGAY_TAO("ngayTao");

    private final String thuocTinh;

    TieuChiSapXepTaiKhoan(String thuocTinh) {
        this.thuocTinh = thuocTinh;
    }

    /** Tên thuộc tính tương ứng của TaiKhoan. */
    public String thuocTinh() {
        return thuocTinh;
    }

    /** Cột có thể rỗng (email, SĐT): ô rỗng luôn xếp cuối, cả khi tăng lẫn giảm dần. */
    public boolean coTheRong() {
        return this == EMAIL || this == SO_DIEN_THOAI;
    }
}
