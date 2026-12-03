package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;

import iuh.fit.se.eclinic.common.enums.GioiTinh;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;

/**
 * Hồ sơ bệnh nhân của tài khoản đang đăng nhập, không che vì người xem là chủ hồ sơ.
 *
 * @param cccdChoDuyet số CCCD (chỉ còn 4 số cuối) đang chờ phòng khám xác minh: số đó đã thuộc hồ sơ khác nên chưa được
 *                     ghi vào hồ sơ này; null khi không có yêu cầu nào đang chờ
 */
public record HoSoCuaToiResponse(TrangThaiLienKet trangThaiLienKet, String cccd, String hoTen, LocalDate ngaySinh,
        GioiTinh gioiTinh, String soDienThoai, String diaChi, String soBaoHiemYTe, String tienSuBenhLy,
        String maNguoiBenh, String maTokenNguoiBenh, String cccdChoDuyet) {
}
