package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import iuh.fit.se.eclinic.common.enums.GioiTinh;
import iuh.fit.se.eclinic.common.enums.KenhDatLich;
import iuh.fit.se.eclinic.common.enums.QuanHeGiamHo;
import iuh.fit.se.eclinic.common.enums.TrangThaiHangDoi;
import iuh.fit.se.eclinic.common.enums.TrangThaiLichHen;

/**
 * 1 lịch hẹn trong danh sách của bác sĩ (lịch hẹn trong ngày) hoặc của quản trị viên (lịch hẹn của 1 ca).
 *
 * @param trangThaiHangDoi trạng thái trong hàng đợi khám (như {@code LichHen.hangDoiHienThi()}), null nếu lịch hẹn
 *                         không thuộc hàng đợi
 * @param xepLaiLuc        lúc bác sĩ đưa bệnh nhân vắng mặt lại hàng đợi (xếp sau mọi người đang chờ); chỉ có khi
 *                         bệnh nhân được đưa lại và vẫn đang chờ khám
 */
public record LichHenTrongCaResponse(
        Long id,
        String maTraCuu,
        Long idLichLamViec,
        TrangThaiLichHen trangThai,
        TrangThaiHangDoi trangThaiHangDoi,
        LocalDateTime xepLaiLuc,
        Integer soThuTu,
        LocalDateTime gioKhamDuKien,
        LocalDateTime gioBatDauKhung,
        LocalDateTime gioKetThucKhung,
        BacSiTomTatResponse bacSi,
        PhongKhamTomTatResponse phongKham,
        String lyDoKham,
        LocalDateTime ngayDat,
        Long idHoSoBenhNhan,
        BenhNhan benhNhan,
        NguoiGiamHo nguoiGiamHo,
        DoiChieu doiChieu,
        String lyDoHuy,
        boolean canDoiLich,
        KenhDatLich kenhDat,
        ChuyenKhoa chuyenKhoa,
        String maLuotKham) {

    /** @param ten tên theo ngôn ngữ của request */
    public record ChuyenKhoa(Long id, String ten) {
    }

    public record BenhNhan(String hoTen, LocalDate ngaySinh, Integer tuoi, GioiTinh gioiTinh, String soDienThoai) {
    }

    public record NguoiGiamHo(String hoTen, QuanHeGiamHo quanHe, String soDienThoai) {
    }

    public record DoiChieu(boolean canDoiChieu, String hoTenDaNhap, LocalDate ngaySinhDaNhap, GioiTinh gioiTinhDaNhap,
            String hoTenGiamHoDaNhap) {
    }
}
