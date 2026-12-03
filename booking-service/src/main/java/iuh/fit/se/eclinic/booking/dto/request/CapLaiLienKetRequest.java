package iuh.fit.se.eclinic.booking.dto.request;

import iuh.fit.se.eclinic.common.enums.CachCapLai;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Nhân viên cấp lại liên kết phiếu khám cho người đã mất link. Nhập đúng 1 trong 2: CCCD của người khám / người giám hộ,
 * hoặc SĐT (SĐT liên hệ của lịch hẹn hay 1 SĐT của hồ sơ).
 */
public record CapLaiLienKetRequest(
        @Pattern(regexp = "\\d{12}", message = "{kiemTra.cccd.dinhDang}")
        String cccd,

        @Pattern(regexp = "0\\d{9}", message = "{kiemTra.soDienThoai.dinhDang}")
        String soDienThoai,

        @NotNull(message = "{kiemTra.cachGui.batBuoc}")
        CachCapLai cachGui) {
}
