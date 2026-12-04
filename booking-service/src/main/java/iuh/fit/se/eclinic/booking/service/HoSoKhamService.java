package iuh.fit.se.eclinic.booking.service;

import java.time.LocalDate;

import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.response.HoSoKhamResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhResponse;
import iuh.fit.se.eclinic.booking.dto.response.LanKhamQuanTriResponse;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;

/** Hồ sơ khám của bệnh nhân cho bác sĩ và quản trị viên. */
public interface HoSoKhamService {

    /** Mở từ danh sách (bấm vào lịch hẹn / số thứ tự). */
    HoSoKhamResponse theoLichHen(Long idTaiKhoanBacSi, Long idLichHen);

    /** Mở bằng mã gõ tay hoặc quét QR; {@code ma} như {@link LichHenService#timTheoMa}. */
    HoSoKhamResponse theoMa(Long idTaiKhoanBacSi, String ma);

    /**
     * Hồ sơ người bệnh dùng chung (như trang công khai /ho-so) của bệnh nhân của 1 lịch hẹn của tôi, mọi trạng thái,
     * không cần 4 số cuối SĐT. Lượt khám chọn sẵn là lượt của lịch hẹn này (null khi chưa khám xong). Lịch hẹn không
     * có và lịch hẹn của bác sĩ khác trả cùng 1 lỗi không tìm thấy.
     */
    HoSoNguoiBenhResponse hoSoNguoiBenh(Long idTaiKhoanBacSi, Long idLichHen);

    /**
     * Sửa hồ sơ bệnh nhân của lịch hẹn sau khi đối chiếu giấy tờ (kèm CCCD người giám hộ của trẻ dưới 14 tuổi), rồi trả
     * hồ sơ khám đọc lại. Số CCCD thuộc hồ sơ khác thì gộp hồ sơ, hoặc gửi quản trị viên duyệt khi cả 2 có tài khoản.
     */
    KetQuaSuaBenhNhan suaBenhNhan(Long idTaiKhoanBacSi, Long idLichHen, SuaHoSoBenhNhanRequest request);

    /** Đã đối chiếu giấy tờ: bỏ đánh dấu cần đối chiếu của lịch hẹn. Gọi lại nhiều lần không đổi gì. */
    void daDoiChieu(Long idTaiKhoanBacSi, Long idLichHen);

    /**
     * Quản trị viên: các lượt đã khám xong của 1 hồ sơ bệnh nhân, giờ khám muộn nhất trước, kèm kết quả khám. Lọc bác
     * sĩ, chuyên khoa, khoảng ngày (đều tuỳ chọn, không giới hạn độ dài khoảng).
     */
    TrangDuLieu<HoSoKhamResponse.LanKham> lanKhamChoQuanTri(Long idHoSo, Long idBacSi, Long idChuyenKhoa,
            LocalDate tuNgay, LocalDate denNgay, int trang, int kichThuoc);

    /**
     * Quản trị viên: 1 lượt đã khám xong của hồ sơ, kèm id lượt cũ hơn / mới hơn trong mọi lượt đã khám của hồ sơ.
     * Lượt chưa hoàn thành hoặc không thuộc hồ sơ trả lỗi không tìm thấy.
     */
    LanKhamQuanTriResponse lanKhamChiTietChoQuanTri(Long idHoSo, Long idLichHen);

}
