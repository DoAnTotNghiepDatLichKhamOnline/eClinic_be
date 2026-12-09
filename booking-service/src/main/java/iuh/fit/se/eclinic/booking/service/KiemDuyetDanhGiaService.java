package iuh.fit.se.eclinic.booking.service;

import java.util.List;

import iuh.fit.se.eclinic.booking.dto.request.TheoDoiDanhGiaRequest;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichSuDanhGiaResponse;

/**
 * Quản trị viên kiểm duyệt (ẩn / hiện lại) và theo dõi xử lý đánh giá. Không bao giờ sửa số sao hay nhận xét của bệnh
 * nhân; mỗi thao tác ghi 1 dòng lịch sử. {@code id} là id lịch hẹn mang đánh giá.
 */
public interface KiemDuyetDanhGiaService {

    /**
     * Ẩn đánh giá khỏi điểm công khai và trang bác sĩ, kèm lý do. Không có đánh giá -> KHONG_TIM_THAY; đã bị ẩn (quản
     * trị viên khác vừa ẩn) -> DU_LIEU_DA_THAY_DOI.
     */
    DanhGiaQuanTriResponse an(Long idTaiKhoanQuanTri, Long id, String lyDo);

    /** Hiện lại đánh giá đã ẩn, kèm lý do. Không có đánh giá -> KHONG_TIM_THAY; đang hiển thị -> DU_LIEU_DA_THAY_DOI. */
    DanhGiaQuanTriResponse hienLai(Long idTaiKhoanQuanTri, Long id, String lyDo);

    /**
     * Ghi trạng thái theo dõi và ghi chú nội bộ của đánh giá 1-2 sao (lưu sau thắng). Không đổi gì thì không ghi và không
     * thêm lịch sử. Đánh giá 3-5 sao -> DU_LIEU_KHONG_HOP_LE.
     */
    DanhGiaQuanTriResponse capNhatTheoDoi(Long idTaiKhoanQuanTri, Long id, TheoDoiDanhGiaRequest request);

    /** Các thao tác kiểm duyệt / theo dõi trên đánh giá, mới nhất trước. Không có đánh giá -> KHONG_TIM_THAY. */
    List<LichSuDanhGiaResponse> lichSu(Long id);
}
