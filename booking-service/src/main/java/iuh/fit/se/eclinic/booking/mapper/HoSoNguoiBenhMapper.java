package iuh.fit.se.eclinic.booking.mapper;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhResponse;
import iuh.fit.se.eclinic.booking.util.CheThongTin;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.medical.HoSoBenhAn;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import lombok.RequiredArgsConstructor;

/** Chuyển hồ sơ bệnh nhân và các lượt đã khám sang hồ sơ người bệnh công khai. */
@Component
@RequiredArgsConstructor
public class HoSoNguoiBenhMapper {

    private final CaKhamMapper caKhamMapper;
    private final KetQuaKhamMapper ketQuaKhamMapper;

    public HoSoNguoiBenhResponse.BenhNhan toBenhNhan(HoSoBenhNhan hoSo) {
        return new HoSoNguoiBenhResponse.BenhNhan(hoSo.getHoTen(), hoSo.getNgaySinh(), hoSo.getGioiTinh(),
                CheThongTin.cccd(hoSo.getCccd()));
    }

    /** {@code benhAn} null nếu lượt đó chưa có hồ sơ bệnh án; đơn thuốc nên được tải sẵn. */
    public HoSoNguoiBenhResponse.LuotKham toLuotKham(LichHen lichHen, HoSoBenhAn benhAn) {
        LocalDateTime gioKham = lichHen.getKhungGio().getGioBatDau();
        return new HoSoNguoiBenhResponse.LuotKham(lichHen.getMaLuotKham(), lichHen.getMaTraCuu(),
                gioKham.toLocalDate(), gioKham.toLocalTime(), caKhamMapper.toBacSiTomTat(lichHen.getBacSi()),
                lichHen.getBacSi().getChuyenKhoa().ten(NgonNgu.hienTai()),
                caKhamMapper.toPhongKhamTomTat(lichHen.getPhongKham()), LichHenMapper.hoTenBenhNhanDaNhap(lichHen),
                LichHenMapper.hoTenGiamHoDaNhap(lichHen), ketQuaKhamMapper.toResponse(benhAn));
    }

}
