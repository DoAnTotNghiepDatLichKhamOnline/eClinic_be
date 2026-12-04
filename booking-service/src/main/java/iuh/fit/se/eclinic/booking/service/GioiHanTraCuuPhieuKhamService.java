package iuh.fit.se.eclinic.booking.service;

/**
 * Giới hạn số lần nhập sai mã tra cứu / 4 số cuối SĐT khi khách mở phiếu khám, đếm trên Redis theo từng mã tra cứu và
 * từng địa chỉ IP. Chỉ lần sai mới bị đếm.
 */
public interface GioiHanTraCuuPhieuKhamService {

    /** Ném GUI_LAI_QUA_NHANH nếu IP hoặc mã đang bị khoá do nhập sai đủ số lần, kể cả khi lần này nhập đúng. */
    void kiemTraKhoa(String maTraCuu, String diaChiIp);

    /** Ghi nhận 1 lần nhập sai cho cả mã và IP; lần sai đầu mở cửa sổ đếm. */
    void ghiNhanSai(String maTraCuu, String diaChiIp);

    /** Nhập đúng: xoá số lần sai của mã, giữ nguyên số lần sai của IP. */
    void xoa(String maTraCuu);

}
