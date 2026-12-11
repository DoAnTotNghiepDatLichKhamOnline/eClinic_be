package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

/** 1 ca đã hủy không khôi phục được khi bác sĩ công tác lại: giờ, phòng cũ và lý do. */
public record CaBoQua(Long idLichLamViec, LocalDate ngay, LocalTime gioBatDau, LocalTime gioKetThuc, String tenPhong,
        String lyDo) {
}
