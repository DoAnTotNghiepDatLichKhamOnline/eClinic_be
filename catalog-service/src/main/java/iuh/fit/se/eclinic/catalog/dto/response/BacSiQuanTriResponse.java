package iuh.fit.se.eclinic.catalog.dto.response;

import iuh.fit.se.eclinic.common.enums.TrangThaiBacSi;
import iuh.fit.se.eclinic.common.enums.TrangThaiTaiKhoan;

/**
 * 1 dòng của danh bạ bác sĩ cho quản trị viên (kể cả bác sĩ ngừng công tác).
 *
 * @param soCaSapToi số ca còn hoạt động chưa bắt đầu
 * @param ngungCongTacChuaXong đã ngừng công tác nhưng còn ca sắp tới hoặc tài khoản chưa bị vô hiệu hoá: chạy lại
 *        "ngừng công tác" để hoàn tất
 */
public record BacSiQuanTriResponse(
        Long id,
        String maBacSi,
        String hoTen,
        String email,
        String soDienThoai,
        String anhDaiDien,
        String hocVi,
        String soGiayPhep,
        Long idChuyenKhoa,
        String tenChuyenKhoa,
        long soLuotDaKham,
        TrangThaiBacSi trangThai,
        TrangThaiTaiKhoan trangThaiTaiKhoan,
        boolean phaiDoiMatKhau,
        long soCaSapToi,
        boolean ngungCongTacChuaXong) {
}
