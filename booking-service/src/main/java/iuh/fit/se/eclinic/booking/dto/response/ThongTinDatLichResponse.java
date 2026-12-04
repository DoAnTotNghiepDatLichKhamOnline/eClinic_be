package iuh.fit.se.eclinic.booking.dto.response;

import java.util.List;

/**
 * Mọi thứ để điền sẵn form đặt lịch cho bệnh nhân đã đăng nhập, trong 1 lần gọi.
 *
 * @param banThanCoBaoHiemYTeGanNhat    lịch hẹn đặt gần nhất cho bản thân có khai BHYT
 * @param nguoiThanCoBaoHiemYTeGanNhat  id các người thân đã lưu mà lịch hẹn tài khoản đặt gần nhất cho họ có khai BHYT
 */
public record ThongTinDatLichResponse(
        HoSoCuaToiResponse banThan,
        String emailTaiKhoan,
        List<NguoiThanDaLuuResponse> nguoiThan,
        LanDatGanNhat lanDatGanNhat,
        boolean banThanCoBaoHiemYTeGanNhat,
        List<Long> nguoiThanCoBaoHiemYTeGanNhat) {

    public record LanDatGanNhat(Long idChuyenKhoa, String tenChuyenKhoa, Long idBacSi, String hoTenBacSi) {
    }
}
