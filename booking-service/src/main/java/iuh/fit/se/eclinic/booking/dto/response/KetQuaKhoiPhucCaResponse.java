package iuh.fit.se.eclinic.booking.dto.response;

import java.util.List;

/** Kết quả khôi phục các ca đã hủy khi bác sĩ ngừng công tác (API nội bộ, catalog-service gọi khi công tác lại). */
public record KetQuaKhoiPhucCaResponse(int soCaKhoiPhuc, int soCaDoiPhong, int soLichHenKhoiPhuc,
        List<CaBoQua> cacCaBoQua) {
}
