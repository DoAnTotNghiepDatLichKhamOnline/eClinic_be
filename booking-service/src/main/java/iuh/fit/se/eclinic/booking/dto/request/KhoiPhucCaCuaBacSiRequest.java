package iuh.fit.se.eclinic.booking.dto.request;

import jakarta.validation.constraints.NotNull;

/** API nội bộ: catalog-service nhờ khôi phục các ca đã hủy khi bác sĩ ngừng công tác, nay bác sĩ công tác lại. */
public record KhoiPhucCaCuaBacSiRequest(

        @NotNull(message = "{kiemTra.taiKhoanQuanTri.batBuoc}")
        Long idTaiKhoanQuanTri) {
}
