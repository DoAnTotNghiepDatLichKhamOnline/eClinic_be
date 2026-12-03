package iuh.fit.se.eclinic.booking.service;

/** @param idHoSoBenhNhan hồ sơ còn lại sau khi sửa: hồ sơ giữ khi đã gộp, còn lại là chính hồ sơ vừa sửa */
public record KetQuaSuaHoSo(Long idHoSoBenhNhan, KetQuaGop ketQuaGop) {
}
