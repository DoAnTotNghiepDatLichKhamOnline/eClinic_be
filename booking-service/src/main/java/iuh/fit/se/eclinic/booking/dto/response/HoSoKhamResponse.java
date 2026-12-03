package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import iuh.fit.se.eclinic.common.enums.GioiTinh;
import iuh.fit.se.eclinic.common.enums.TrangThaiLichHen;
import iuh.fit.se.eclinic.common.util.DinhDanhKhiKham;

/**
 * Hồ sơ khám bác sĩ mở từ 1 lịch hẹn của mình: lịch hẹn, hồ sơ bệnh nhân đầy đủ và các lần khám trước.
 *
 * @param coBaoHiemYTe     bệnh nhân khai có BHYT lúc đặt lịch: số thẻ BHYT bắt buộc trước khi hoàn thành khám
 * @param cccdGiamHo       CCCD người giám hộ đã ghi cho lượt khám này; null nếu chưa có
 * @param choGopHoSo       số CCCD bác sĩ / quản trị viên nhập thuộc hồ sơ của tài khoản khác: đang chờ quản trị viên duyệt
 *                         gộp, vẫn hoàn thành khám được
 * @param dinhDanhConThieu giấy tờ còn thiếu trước khi hoàn thành khám ({@link DinhDanhKhiKham}); rỗng = đủ
 */
public record HoSoKhamResponse(
        LichHenTrongCaResponse lichHen,
        HoSoBenhNhan hoSoBenhNhan,
        KetQuaKhamResponse ketQua,
        List<LanKham> lanKhamTruoc,
        boolean coBaoHiemYTe,
        String cccdGiamHo,
        boolean choGopHoSo,
        List<DinhDanhKhiKham.Thieu> dinhDanhConThieu) {

    public record HoSoBenhNhan(Long id, String cccd, String hoTen, LocalDate ngaySinh, Integer tuoi, GioiTinh gioiTinh,
            String soDienThoai, String diaChi, String soBaoHiemYTe, String tienSuBenhLy, boolean daLienKetTaiKhoan,
            String maNguoiBenh) {
    }

    /** @param ketQua null nếu lần khám đó chưa có hồ sơ bệnh án */
    public record LanKham(Long idLichHen, String maTraCuu, LocalDate ngay, LocalDateTime gioKhamDuKien,
            BacSiTomTatResponse bacSi, String tenChuyenKhoa, TrangThaiLichHen trangThai, String lyDoKham,
            KetQuaKhamResponse ketQua) {
    }
}
