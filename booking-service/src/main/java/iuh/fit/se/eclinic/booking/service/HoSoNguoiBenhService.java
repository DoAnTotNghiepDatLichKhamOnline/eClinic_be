package iuh.fit.se.eclinic.booking.service;

import java.util.Optional;

import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhTomTatResponse;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;

/**
 * Hồ sơ người bệnh dùng chung (trang công khai mở bằng mã người bệnh hoặc QR). {@code ma} nhận:
 * <ul>
 * <li>mã người bệnh {@code BN…} (không phân biệt hoa thường), kể cả mã cũ của hồ sơ đã bị gộp;</li>
 * <li>token QR hồ sơ, kể cả token cũ của hồ sơ đã bị gộp;</li>
 * <li>mã sổ khám của 1 lượt khám (link sổ khám cũ): mở hồ sơ của lượt đó và chọn sẵn lượt đó.</li>
 * </ul>
 * Mã lượt khám {@code LK-…} một mình không mở được gì (mã gần tuần tự, dò được).
 */
public interface HoSoNguoiBenhService {

    /** Hồ sơ theo mã người bệnh hoặc token QR hồ sơ (kể cả bí danh sau gộp); không nhận mã sổ khám. */
    Optional<HoSoBenhNhan> timTheoMa(String ma);

    HoSoNguoiBenhTomTatResponse tomTat(String ma);

    /**
     * Hồ sơ đầy đủ: chủ hồ sơ đang đăng nhập không cần {@code bonSoCuoi}; người khác phải nhập đúng 4 số cuối của 1 SĐT
     * đã dùng cho hồ sơ, sai đủ số lần thì bị khoá như sổ khám.
     */
    HoSoNguoiBenhResponse xem(String ma, String bonSoCuoi);

    /**
     * Hồ sơ đầy đủ của 1 hồ sơ, <b>không</b> kiểm tra 4 số cuối SĐT: nơi gọi phải tự xác nhận người xem đã được phép
     * (ví dụ bác sĩ của 1 lịch hẹn của hồ sơ này). {@code maLuotKhamChon} là lượt khám chọn sẵn, hoặc null.
     */
    HoSoNguoiBenhResponse dayDu(HoSoBenhNhan hoSo, String maLuotKhamChon);

    /** Ảnh PNG mã QR chứa link hồ sơ (luôn theo token hiện tại của hồ sơ). */
    byte[] taoQr(String ma, Integer kichThuoc);

}
