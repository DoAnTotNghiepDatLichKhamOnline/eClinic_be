package iuh.fit.se.eclinic.booking.dto.response;

/**
 * 1 lượt đã khám xong của 1 hồ sơ bệnh nhân, cho quản trị viên xem (chỉ đọc).
 *
 * @param lichHen         lịch hẹn của lượt khám, kèm bác sĩ, phòng khám, mã lượt khám và người giám hộ
 * @param hoSoBenhNhan    hồ sơ bệnh nhân, tuổi tính tại giờ khám
 * @param ketQua          kết quả khám; null nếu bác sĩ chưa nhập hồ sơ bệnh án
 * @param idLanKhamCuHon  id lịch hẹn của lượt đã khám liền trước của cùng hồ sơ; null nếu đây là lượt cũ nhất
 * @param idLanKhamMoiHon id lịch hẹn của lượt đã khám liền sau của cùng hồ sơ; null nếu đây là lượt mới nhất
 */
public record LanKhamQuanTriResponse(
        LichHenTrongCaResponse lichHen,
        HoSoKhamResponse.HoSoBenhNhan hoSoBenhNhan,
        KetQuaKhamResponse ketQua,
        Long idLanKhamCuHon,
        Long idLanKhamMoiHon) {
}
