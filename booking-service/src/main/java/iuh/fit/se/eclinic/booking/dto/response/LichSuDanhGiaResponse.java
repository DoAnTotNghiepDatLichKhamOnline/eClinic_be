package iuh.fit.se.eclinic.booking.dto.response;

import java.time.LocalDateTime;

import iuh.fit.se.eclinic.booking.dto.response.CauHinhQuanTriResponse.QuanTriThucHien;
import iuh.fit.se.eclinic.common.enums.HanhDongDanhGia;

/**
 * 1 thao tác của quản trị viên trên 1 đánh giá. AN / HIEN_LAI: {@code lyDo} là lý do. THEO_DOI: {@code giaTriTruoc} /
 * {@code giaTriSau} là trạng thái theo dõi trước / sau, {@code lyDo} là ghi chú nội bộ đã lưu (có thể null).
 */
public record LichSuDanhGiaResponse(
        Long id,
        HanhDongDanhGia hanhDong,
        String lyDo,
        String giaTriTruoc,
        String giaTriSau,
        LocalDateTime ngayTao,
        QuanTriThucHien quanTri) {
}
