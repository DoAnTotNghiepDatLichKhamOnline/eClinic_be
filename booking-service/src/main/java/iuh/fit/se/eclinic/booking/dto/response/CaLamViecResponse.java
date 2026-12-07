package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonInclude;

import iuh.fit.se.eclinic.common.enums.TrangThaiLichLamViec;

/**
 * 1 ca làm việc trên lịch của bác sĩ / lịch toàn viện của quản trị viên.
 *
 * @param emailBacSi email đăng nhập của bác sĩ: chỉ có ở lịch toàn viện của quản trị viên, nơi khác là null (bỏ khỏi JSON)
 */
public record CaLamViecResponse(
        Long idLichLamViec,
        LocalDate ngay,
        LocalTime gioBatDau,
        LocalTime gioKetThuc,
        Integer soLuotToiDaMoiGio,
        Integer thoiLuongLuotPhut,
        TrangThaiLichLamViec trangThai,
        BacSiTomTatResponse bacSi,
        String tenChuyenKhoa,
        PhongKhamTomTatResponse phongKham,
        long tongSoLuot,
        long soLuotDaDat,
        long soLuotConTrong,
        @JsonInclude(JsonInclude.Include.NON_NULL) String emailBacSi) {
}
