package iuh.fit.se.eclinic.notification.dto.request;

import iuh.fit.se.eclinic.common.enums.NgonNgu;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Một SMS cần gửi từ service nguồn (API nội bộ). */
public record TaoSmsRequest(
        @NotBlank @Size(max=64) @Pattern(regexp="[a-z-]+:[0-9]+", message="{kiemTra.maNguon.dinhDang}") String maNguon,
        @NotBlank @Pattern(regexp="\\+?[0-9]{9,15}") @Size(max=20) String soDienThoaiNhan,
        @NotNull NgonNgu ngonNgu,
        @NotBlank @Size(max=80) String khoaMau,
        @Size(max=20000) String thamSo,
        Long idLichHen) { }
