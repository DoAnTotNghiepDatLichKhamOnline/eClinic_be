package iuh.fit.se.eclinic.booking.service;

/**
 * Giới hạn số lần nhập sai 4 số cuối SĐT khi xem sổ khám bệnh hoặc hồ sơ người bệnh, đếm trên Redis. {@code khoa} là
 * khoá Redis đầy đủ, lấy từ {@link #khoaSoKham} hoặc {@link #khoaHoSoNguoiBenh}.
 */
public interface GioiHanXemSoKhamService {

    /** Khoá đếm của sổ khám 1 lượt khám (theo hồ sơ bệnh án). */
    static String khoaSoKham(Long idHoSoBenhAn) {
        return "so-kham:sai:" + idHoSoBenhAn;
    }

    /** Khoá đếm của hồ sơ người bệnh (theo hồ sơ bệnh nhân). */
    static String khoaHoSoNguoiBenh(Long idHoSoBenhNhan) {
        return "ho-so-nguoi-benh:sai:" + idHoSoBenhNhan;
    }

    /** Ném GUI_LAI_QUA_NHANH nếu đang bị khoá do nhập sai đủ số lần, kể cả khi lần này nhập đúng. */
    void kiemTraKhoa(String khoa);

    /** Ghi nhận 1 lần nhập sai; lần sai đầu mở cửa sổ đếm. */
    void ghiNhanSai(String khoa);

    /** Nhập đúng: xoá số lần sai đã đếm. */
    void xoa(String khoa);

}
