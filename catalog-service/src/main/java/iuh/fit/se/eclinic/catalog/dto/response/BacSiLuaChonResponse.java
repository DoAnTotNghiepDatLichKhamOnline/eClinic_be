package iuh.fit.se.eclinic.catalog.dto.response;

import iuh.fit.se.eclinic.common.enums.TrangThaiBacSi;
import iuh.fit.se.eclinic.common.enums.TrangThaiTaiKhoan;

/** 1 bác sĩ trong ô chọn của quản trị viên (kể cả bác sĩ ngừng công tác): chỉ các trường để hiển thị và lọc. */
public record BacSiLuaChonResponse(
        Long id,
        String hoTen,
        String hocVi,
        Long idChuyenKhoa,
        String tenChuyenKhoa,
        TrangThaiBacSi trangThai,
        TrangThaiTaiKhoan trangThaiTaiKhoan) {
}
