package iuh.fit.se.eclinic.medical.dto.response;

import java.time.LocalDateTime;

import tools.jackson.databind.JsonNode;

/** Bản nháp form khám đã lưu tạm: phiên bản hồ sơ bệnh án lúc lưu, JSON form khám, lần lưu gần nhất. */
public record BanNhapKhamResponse(Integer phienBanNen, JsonNode duLieu, LocalDateTime ngayCapNhat) {
}
