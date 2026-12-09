package iuh.fit.se.eclinic.booking.dto.response;

import iuh.fit.se.eclinic.common.enums.GioiTinh;

/**
 * Bệnh nhân trên phiếu khám công khai: chỉ năm sinh, CCCD, SĐT và email đã che.
 *
 * @param soDienThoai SĐT nhận thông báo (đã che); null khi có người giám hộ (SĐT nằm ở người giám hộ)
 * @param email email nhận thông báo (đã che); null khi khách không nhập và không đặt bằng tài khoản
 */
public record BenhNhanPhieuKhamResponse(String hoTen, Integer namSinh, GioiTinh gioiTinh, String cccd,
        String soDienThoai, String email) {
}
