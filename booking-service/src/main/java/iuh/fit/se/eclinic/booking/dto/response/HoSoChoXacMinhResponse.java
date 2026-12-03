package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;

/**
 * 1 hồ sơ bệnh nhân đang chờ quản trị viên xác minh trước khi gắn vào tài khoản.
 *
 * @param khopSoDienThoai SĐT của tài khoản là 1 trong các SĐT của hồ sơ
 * @param khopNgaySinh ngày sinh khai lúc đăng ký trùng ngày sinh của hồ sơ (false khi tài khoản không khai)
 */
public record HoSoChoXacMinhResponse(HoSo hoSo, TaiKhoan taiKhoan, boolean khopHoTen, boolean khopSoDienThoai,
        boolean khopNgaySinh) {

    /** @param soLichHen số lịch hẹn (mọi trạng thái) của hồ sơ: tài khoản sẽ xem được nếu được duyệt */
    public record HoSo(Long id, String hoTen, LocalDate ngaySinh, String cccd, String soDienThoai, long soLichHen) {
    }

    /** @param ngaySinh ngày sinh khai lúc đăng ký (chưa kiểm chứng), có thể null */
    public record TaiKhoan(Long id, String hoTen, String email, String soDienThoai, LocalDate ngaySinh) {
    }

}
