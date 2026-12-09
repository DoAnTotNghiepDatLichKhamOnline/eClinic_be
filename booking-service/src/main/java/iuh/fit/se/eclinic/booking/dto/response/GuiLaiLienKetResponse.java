package iuh.fit.se.eclinic.booking.dto.response;

/**
 * Nơi đã gửi lại link phiếu khám, đều đã che; null khi lịch hẹn không có kênh đó.
 *
 * @param soDienThoaiDaGui SĐT nhận SMS, ví dụ {@code 090****567}
 * @param emailDaGui email nhận thư, ví dụ {@code b***@gmail.com}
 */
public record GuiLaiLienKetResponse(String soDienThoaiDaGui, String emailDaGui) {
}
