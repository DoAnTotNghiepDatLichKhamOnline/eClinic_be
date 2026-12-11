package iuh.fit.se.eclinic.catalog.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Bác sĩ vừa công tác lại, kèm kết quả khôi phục các ca đã hủy khi bác sĩ ngừng công tác. */
public record KetQuaCongTacLaiResponse(HoSoBacSiQuanTriResponse bacSi, int soCaKhoiPhuc, int soCaDoiPhong,
        int soLichHenKhoiPhuc, List<CaBoQua> cacCaBoQua) {

    /** 1 ca đã hủy không khôi phục được vì vướng lịch: giờ, phòng cũ và lý do. */
    public record CaBoQua(Long idLichLamViec, LocalDate ngay, LocalTime gioBatDau, LocalTime gioKetThuc,
            String tenPhong, String lyDo) {
    }
}
