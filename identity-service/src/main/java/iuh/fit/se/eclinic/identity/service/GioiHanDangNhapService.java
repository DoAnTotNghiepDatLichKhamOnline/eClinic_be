package iuh.fit.se.eclinic.identity.service;

import iuh.fit.se.eclinic.identity.util.ChuanHoa;

/** Đếm số lần nhập sai mật khẩu trên Redis, khoá {@code dang-nhap:sai:<dinhDanh>}. */
public interface GioiHanDangNhapService {

    /**
     * Định danh bộ đếm đăng nhập của 1 tài khoản đã tìm thấy: đăng nhập qua SĐT hay qua email đều cộng vào đây, đặt lại /
     * đổi mật khẩu xoá nó.
     */
    static String khoaTaiKhoan(Long idTaiKhoan) {
        return "tk:" + idTaiKhoan;
    }

    /**
     * Định danh bộ đếm khi tên đăng nhập không thuộc tài khoản nào. Có tiền tố riêng để chuỗi người dùng gõ (vd "tk:5")
     * không trùng được bộ đếm của 1 tài khoản.
     */
    static String khoaTenDangNhap(String tenDangNhap) {
        return "ten:" + (ChuanHoa.laSoDienThoai(tenDangNhap) ? ChuanHoa.soDienThoai(tenDangNhap)
                : ChuanHoa.email(tenDangNhap));
    }

    /** true nếu định danh đã sai đủ số lần tối đa và còn trong thời gian khoá. */
    boolean dangBiKhoa(String dinhDanh);

    /** Ghi nhận 1 lần sai; trả về số lần sai hiện tại. */
    long ghiNhanThatBai(String dinhDanh);

    /** Xoá bộ đếm (đăng nhập thành công, đặt lại / đổi mật khẩu). */
    void xoa(String dinhDanh);

}
