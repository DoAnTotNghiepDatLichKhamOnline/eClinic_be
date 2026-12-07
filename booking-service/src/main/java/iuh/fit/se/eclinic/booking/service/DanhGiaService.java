package iuh.fit.se.eclinic.booking.service;

import java.util.List;

import iuh.fit.se.eclinic.booking.dto.request.BoLocDanhGiaQuanTri;
import iuh.fit.se.eclinic.booking.dto.request.DanhGiaRequest;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaCuaBacSiResponse;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaCuaToiResponse;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.TongQuanDanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.TongQuanDanhGiaResponse;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;

/** Bệnh nhân đánh giá lượt khám đã hoàn thành. */
public interface DanhGiaService {

    /** Bệnh nhân đánh giá 1 lượt khám đã khám xong mà mình được xem kết quả. */
    DanhGiaCuaToiResponse gui(Long idTaiKhoan, String maPhieuKham, DanhGiaRequest request);

    /** Thay số sao và nhận xét trong thời hạn sửa (cấu hình soNgayDuocSuaDanhGia) kể từ lúc gửi. */
    DanhGiaCuaToiResponse sua(Long idTaiKhoan, String maPhieuKham, DanhGiaRequest request);

    /** Điểm trung bình, số đánh giá và phân bố theo sao của bác sĩ đang đăng nhập. */
    TongQuanDanhGiaResponse tongQuanCuaBacSi(Long idTaiKhoanBacSi);

    /** Đánh giá bác sĩ đang đăng nhập nhận được, mới nhất trước, không có tên bệnh nhân. */
    TrangDuLieu<DanhGiaCuaBacSiResponse> cuaBacSi(Long idTaiKhoanBacSi, int trang, int kichThuoc);

    /**
     * Đánh giá cho quản trị viên theo bộ lọc và các mức sao {@code soSao} (null hoặc rỗng = mọi mức), mới nhất trước.
     * Ngày kết thúc trước ngày bắt đầu -> DU_LIEU_KHONG_HOP_LE.
     */
    TrangDuLieu<DanhGiaQuanTriResponse> choQuanTri(BoLocDanhGiaQuanTri boLoc, List<Integer> soSao, int trang,
            int kichThuoc);

    /** Điểm trung bình, số đánh giá, phân bố theo sao và số đánh giá 1-2 sao theo bộ lọc (không lọc mức sao). */
    TongQuanDanhGiaQuanTriResponse tongQuanChoQuanTri(BoLocDanhGiaQuanTri boLoc);
}
