package iuh.fit.se.eclinic.booking.service;

import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.response.HoSoKhamResponse;

/** Hồ sơ khám của bệnh nhân cho bác sĩ. */
public interface HoSoKhamService {

    /** Mở từ danh sách (bấm vào lịch hẹn / số thứ tự). */
    HoSoKhamResponse theoLichHen(Long idTaiKhoanBacSi, Long idLichHen);

    /** Mở bằng mã gõ tay hoặc quét QR; {@code ma} như {@link LichHenService#timTheoMa}. */
    HoSoKhamResponse theoMa(Long idTaiKhoanBacSi, String ma);

    /**
     * Sửa hồ sơ bệnh nhân của lịch hẹn sau khi đối chiếu giấy tờ (kèm CCCD người giám hộ của trẻ dưới 14 tuổi), rồi trả
     * hồ sơ khám đọc lại. Số CCCD thuộc hồ sơ khác thì gộp hồ sơ, hoặc gửi quản trị viên duyệt khi cả 2 có tài khoản.
     */
    KetQuaSuaBenhNhan suaBenhNhan(Long idTaiKhoanBacSi, Long idLichHen, SuaHoSoBenhNhanRequest request);

    /** Đã đối chiếu giấy tờ: bỏ đánh dấu cần đối chiếu của lịch hẹn. Gọi lại nhiều lần không đổi gì. */
    void daDoiChieu(Long idTaiKhoanBacSi, Long idLichHen);

}
