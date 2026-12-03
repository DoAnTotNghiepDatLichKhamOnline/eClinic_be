package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;

/**
 * Phần đầu của hồ sơ người bệnh ai có mã / QR cũng xem được: không có danh sách lượt khám.
 *
 * @param maToken        token QR hồ sơ (dùng cho ảnh QR và link)
 * @param lienKet        link trang hồ sơ người bệnh, cũng là nội dung QR
 * @param maLuotKhamChon mã lượt khám của link sổ khám cũ vừa mở (để trang mở sẵn lượt đó); null khi mở bằng mã hồ sơ
 * @param laChuHoSo      người gọi đăng nhập bằng tài khoản đã liên kết hồ sơ: xem đầy đủ không cần 4 số cuối SĐT
 */
public record HoSoNguoiBenhTomTatResponse(String maNguoiBenh, String maToken, String lienKet, String hoTenChe,
        Integer namSinh, long soLuotKham, LocalDate ngayKhamGanNhat, String maLuotKhamChon, boolean laChuHoSo) {
}
