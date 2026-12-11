package iuh.fit.se.eclinic.medical.dto.request;

import tools.jackson.databind.JsonNode;

/**
 * Lưu tạm form khám. {@code phienBanNen} = phiên bản hồ sơ bệnh án đang mở (null khi chưa có hồ sơ bệnh án);
 * {@code duLieu} = JSON form khám do frontend quản lý (object, tối đa 200.000 ký tự). JSON {@code null} đến dưới dạng
 * NullNode nên service tự kiểm tra.
 */
public record BanNhapKhamRequest(Integer phienBanNen, JsonNode duLieu) {
}
