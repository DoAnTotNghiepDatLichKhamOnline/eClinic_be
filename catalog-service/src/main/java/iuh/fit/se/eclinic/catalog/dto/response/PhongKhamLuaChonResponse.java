package iuh.fit.se.eclinic.catalog.dto.response;

import iuh.fit.se.eclinic.common.enums.TrangThaiPhongKham;

/** 1 phòng khám trong ô chọn của quản trị viên (kể cả phòng ngừng hoạt động): chỉ các trường để hiển thị và lọc. */
public record PhongKhamLuaChonResponse(
        Long id,
        String tenPhong,
        String tang,
        Long idChuyenKhoa,
        String tenChuyenKhoa,
        TrangThaiPhongKham trangThai) {
}
