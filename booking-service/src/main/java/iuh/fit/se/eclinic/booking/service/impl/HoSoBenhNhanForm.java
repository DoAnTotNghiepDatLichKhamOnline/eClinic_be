package iuh.fit.se.eclinic.booking.service.impl;

import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.util.ChuanHoaTen;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;

/** Chép các trường của form sửa hồ sơ bệnh nhân vào hồ sơ, trừ số CCCD (bên gọi tự xử lý: điền mới hoặc gộp hồ sơ). */
final class HoSoBenhNhanForm {

    private HoSoBenhNhanForm() {
    }

    static void gan(HoSoBenhNhan hoSo, SuaHoSoBenhNhanRequest request) {
        hoSo.setHoTen(ChuanHoaTen.gon(request.hoTen()));
        hoSo.setNgaySinh(request.ngaySinh());
        hoSo.setGioiTinh(request.gioiTinh());
        hoSo.setSoDienThoai(request.soDienThoai());
        hoSo.setDiaChi(rongThanhNull(request.diaChi()));
        hoSo.setSoBaoHiemYTe(rongThanhNull(request.soBaoHiemYTe()));
    }

    static String rongThanhNull(String chuoi) {
        return chuoi == null || chuoi.isBlank() ? null : chuoi.trim();
    }

}
