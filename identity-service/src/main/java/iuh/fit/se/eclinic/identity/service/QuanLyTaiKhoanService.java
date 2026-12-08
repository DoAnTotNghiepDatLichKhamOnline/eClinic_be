package iuh.fit.se.eclinic.identity.service;

import org.springframework.data.domain.Sort;

import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.enums.TrangThaiTaiKhoan;
import iuh.fit.se.eclinic.common.enums.VaiTro;
import iuh.fit.se.eclinic.identity.dto.request.CapNhatTrangThaiTaiKhoanRequest;
import iuh.fit.se.eclinic.identity.dto.response.ChiTietTaiKhoanResponse;
import iuh.fit.se.eclinic.identity.dto.response.TaiKhoanQuanTriResponse;
import iuh.fit.se.eclinic.identity.enums.TieuChiSapXepTaiKhoan;

/**
 * Quản trị viên quản lý tài khoản: danh sách, chi tiết, vô hiệu hoá / kích hoạt lại, gửi liên kết đặt lại mật khẩu,
 * xoá.
 */
public interface QuanLyTaiKhoanService {

    /**
     * Danh sách tài khoản, sắp theo {@code sapXep} / {@code chieu} trên toàn bộ kết quả (id là tiêu chí phụ,
     * cùng chiều); email / SĐT rỗng luôn xếp cuối. Từ khoá khớp họ tên (Đ = D), email hoặc SĐT
     * (bỏ khoảng trắng, dấu chấm, gạch ngang; +84 = 0).
     */
    TrangDuLieu<TaiKhoanQuanTriResponse> timKiem(Long idNguoiThucHien, String tuKhoa, VaiTro vaiTro,
            TrangThaiTaiKhoan trangThai, TieuChiSapXepTaiKhoan sapXep, Sort.Direction chieu, int trang,
            int kichThuoc);

    /** Ném KHONG_TIM_THAY nếu không có tài khoản này. */
    ChiTietTaiKhoanResponse layChiTiet(Long idNguoiThucHien, Long id);

    /** Vô hiệu hoá (bắt buộc lý do) hoặc kích hoạt lại 1 tài khoản; cả 2 đều gửi email cho chủ tài khoản. */
    ChiTietTaiKhoanResponse capNhatTrangThai(Long idNguoiThucHien, Long id, CapNhatTrangThaiTaiKhoanRequest request);

    /**
     * Gửi liên kết đặt lại mật khẩu (như quên mật khẩu) tới email của 1 tài khoản đang hoạt động, có email và không
     * phải quản trị viên. Khác quên mật khẩu: báo rõ lý do từ chối và số phút chờ còn lại (GUI_LAI_QUA_NHANH).
     */
    void guiLienKetDatLaiMatKhau(Long idNguoiThucHien, Long id);

    /** Xoá hẳn 1 tài khoản chưa được dữ liệu nào tham chiếu. */
    void xoa(Long idNguoiThucHien, Long id);

}
