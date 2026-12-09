package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import iuh.fit.se.eclinic.booking.dto.response.CauHinhQuanTriResponse.QuanTriThucHien;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;

/**
 * 1 đánh giá trong danh sách của quản trị viên, kèm bệnh nhân, bác sĩ và chuyên khoa của lượt khám, trạng thái kiểm
 * duyệt và theo dõi xử lý ({@code theoDoi} null với đánh giá 3-5 sao).
 */
public record DanhGiaQuanTriResponse(
        Long id,
        int soSao,
        String nhanXet,
        LocalDateTime ngayTao,
        LocalDateTime ngayCapNhat,
        String maTraCuu,
        LocalDate ngayKham,
        Long idHoSoBenhNhan,
        String tenBenhNhan,
        Long idBacSi,
        String tenBacSi,
        String tenChuyenKhoa,
        KiemDuyet kiemDuyet,
        TheoDoi theoDoi) {

    /** Đã ẩn hay chưa; lý do, lúc và người ẩn chỉ có khi đang ẩn. */
    public record KiemDuyet(boolean daAn, String lyDo, LocalDateTime luc, QuanTriThucHien quanTri) {
    }

    /** Trạng thái theo dõi (chưa ai cập nhật = CHUA_XU_LY), ghi chú nội bộ, lần cập nhật gần nhất. */
    public record TheoDoi(TrangThaiTheoDoiDanhGia trangThai, String ghiChu, LocalDateTime luc,
            QuanTriThucHien quanTri) {
    }
}
