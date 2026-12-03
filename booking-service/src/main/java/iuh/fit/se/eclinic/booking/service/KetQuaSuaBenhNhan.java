package iuh.fit.se.eclinic.booking.service;

import iuh.fit.se.eclinic.booking.dto.response.HoSoKhamResponse;

/** Bác sĩ sửa hồ sơ bệnh nhân của lịch hẹn: hồ sơ khám đọc lại sau khi sửa và có gộp hồ sơ không. */
public record KetQuaSuaBenhNhan(HoSoKhamResponse hoSoKham, KetQuaGop ketQuaGop) {
}
