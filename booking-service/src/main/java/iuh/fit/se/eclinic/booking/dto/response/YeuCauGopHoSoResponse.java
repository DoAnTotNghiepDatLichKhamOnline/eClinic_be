package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;

/**
 * 1 yêu cầu gộp 2 hồ sơ bệnh nhân trùng CCCD đang chờ quản trị viên duyệt: 2 hồ sơ thuộc 2 tài khoản khác nhau, hoặc
 * bệnh nhân tự nhập số CCCD của hồ sơ khác ({@code loaiNguoiYeuCau} TAI_KHOAN, chưa kiểm chứng).
 *
 * @param cccd        số CCCD đã nhập, chỉ còn 4 số cuối
 * @param hoSoGiu     hồ sơ đang giữ số CCCD: ở lại, giữ tài khoản của nó
 * @param hoSoBiGop   hồ sơ chưa có CCCD: bị gộp vào hồ sơ giữ, tài khoản của nó không còn hồ sơ
 */
public record YeuCauGopHoSoResponse(
        Long id,
        String cccd,
        LoaiNguoiThucHien loaiNguoiYeuCau,
        String hoTenNguoiYeuCau,
        LocalDateTime ngayTao,
        HoSo hoSoGiu,
        HoSo hoSoBiGop) {

    /** @param taiKhoan null nếu hồ sơ không còn gắn tài khoản */
    public record HoSo(Long id, String maNguoiBenh, String hoTen, LocalDate ngaySinh, String soDienThoai, long soLichHen,
            TaiKhoan taiKhoan) {
    }

    public record TaiKhoan(Long id, String hoTen, String email, String soDienThoai) {
    }
}
