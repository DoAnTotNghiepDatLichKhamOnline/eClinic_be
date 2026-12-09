package iuh.fit.se.eclinic.booking.mapper;

import org.springframework.stereotype.Component;

import iuh.fit.se.eclinic.booking.dto.response.CaLamViecResponse;
import iuh.fit.se.eclinic.booking.repository.LichLamViecRepository.SoLuotCuaCa;
import iuh.fit.se.eclinic.common.entity.scheduling.LichLamViec;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import lombok.RequiredArgsConstructor;

/** Chuyển ca làm việc sang dòng lịch làm việc của bác sĩ / quản trị viên. */
@Component
@RequiredArgsConstructor
public class LichLamViecMapper {

    private final CaKhamMapper caKhamMapper;

    /** @param soLuot null khi ca không còn lượt khám nào (mọi lượt đã huỷ): các số đếm bằng 0 */
    public CaLamViecResponse toResponse(LichLamViec ca, SoLuotCuaCa soLuot) {
        return build(ca, soLuot, null);
    }

    /** Như {@link #toResponse}, kèm email đăng nhập của bác sĩ: chỉ dùng cho lịch toàn viện của quản trị viên. */
    public CaLamViecResponse toQuanTriResponse(LichLamViec ca, SoLuotCuaCa soLuot) {
        return build(ca, soLuot, ca.getBacSi().getTaiKhoan().getEmail());
    }

    private CaLamViecResponse build(LichLamViec ca, SoLuotCuaCa soLuot, String emailBacSi) {
        return new CaLamViecResponse(ca.getId(), ca.getNgayLamViec(), ca.getGioBatDau(), ca.getGioKetThuc(),
                ca.getSoLuotToiDaMoiGio(), ca.getThoiLuongLuotPhut(), ca.getTrangThai(),
                caKhamMapper.toBacSiTomTat(ca.getBacSi()), ca.getBacSi().getChuyenKhoa().ten(NgonNgu.hienTai()),
                caKhamMapper.toPhongKhamTomTat(ca.getPhongKham()),
                soLuot == null ? 0 : soLuot.getTongSoLuot(),
                soLuot == null ? 0 : soLuot.getSoLuotDaDat(),
                soLuot == null ? 0 : soLuot.getSoLuotConTrong(),
                emailBacSi);
    }

}
