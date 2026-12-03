package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import iuh.fit.se.eclinic.common.enums.GioiTinh;

/** Hồ sơ người bệnh đầy đủ: thông tin người bệnh và mọi lượt đã khám xong, mới nhất trước. */
public record HoSoNguoiBenhResponse(HoSoNguoiBenhTomTatResponse tomTat, BenhNhan benhNhan, List<LuotKham> luotKham) {

    /** Thông tin của hồ sơ; CCCD chỉ giữ 3 số cuối. */
    public record BenhNhan(String hoTen, LocalDate ngaySinh, GioiTinh gioiTinh, String cccdChe) {
    }

    /**
     * 1 lượt đã khám xong.
     *
     * @param hoTenBenhNhan họ tên người khám như người đặt đã nhập ở lượt đó
     * @param ketQua        null nếu lượt đó chưa có hồ sơ bệnh án
     */
    public record LuotKham(String maLuotKham, String maTraCuu, LocalDate ngayKham, LocalTime gioKham,
            BacSiTomTatResponse bacSi, String tenChuyenKhoa, PhongKhamTomTatResponse phongKham, String hoTenBenhNhan,
            String hoTenNguoiGiamHo, KetQuaKhamResponse ketQua) {
    }
}
