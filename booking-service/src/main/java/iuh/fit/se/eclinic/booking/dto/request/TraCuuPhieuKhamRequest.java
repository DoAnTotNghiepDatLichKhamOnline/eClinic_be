package iuh.fit.se.eclinic.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Khách mở phiếu khám bằng mã tra cứu ECL-… kèm 4 số cuối SĐT đã dùng khi đặt lịch. */
public record TraCuuPhieuKhamRequest(
        @NotBlank(message = "{kiemTra.maTraCuu.batBuoc}")
        @Pattern(regexp = "(?i)\\s*ECL-\\d{8}-\\d{4}\\s*", message = "{kiemTra.maTraCuu.dinhDang}")
        String maTraCuu,

        @NotBlank(message = "{kiemTra.bonSoCuoi.batBuoc}")
        @Pattern(regexp = "\\s*\\d{4}\\s*", message = "{kiemTra.bonSoCuoi.dinhDang}")
        String bonSoCuoi) {
}
