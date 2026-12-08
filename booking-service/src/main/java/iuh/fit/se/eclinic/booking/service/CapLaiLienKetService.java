package iuh.fit.se.eclinic.booking.service;

import java.util.List;

import iuh.fit.se.eclinic.booking.dto.request.CapLaiLienKetRequest;
import iuh.fit.se.eclinic.booking.dto.request.KhachCapLaiLienKetRequest;
import iuh.fit.se.eclinic.booking.dto.request.TraCuuPhieuKhamRequest;
import iuh.fit.se.eclinic.booking.dto.response.CapLaiLienKetResponse;
import iuh.fit.se.eclinic.booking.dto.response.GuiLaiLienKetResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichHenTrongCaResponse;
import iuh.fit.se.eclinic.booking.dto.response.TraCuuPhieuKhamResponse;

/** Cấp lại liên kết phiếu khám (và sổ khám bệnh nếu đã khám) cho người đã mất link. */
public interface CapLaiLienKetService {

    /** Quản trị viên cấp lại cho 1 lịch hẹn bất kỳ. */
    CapLaiLienKetResponse quanTri(Long idTaiKhoan, Long idLichHen, CapLaiLienKetRequest request);

    /** Bác sĩ cấp lại cho 1 lịch hẹn của chính mình; lịch hẹn của bác sĩ khác coi như không có (404). */
    CapLaiLienKetResponse bacSi(Long idTaiKhoan, Long idLichHen, CapLaiLienKetRequest request);

    /**
     * Khách tự xin: đếm giới hạn trước, gửi qua SMS và email (kênh nào lịch hẹn có) khi mã có thật và SĐT khớp. Không
     * nhập mã tra cứu: gửi phiếu của lịch hẹn đặt gần nhất có SĐT này. Không bao giờ cho biết có khớp hay không.
     */
    void khach(KhachCapLaiLienKetRequest request, String diaChiIp);

    /**
     * Khách đang mở phiếu khám (đã có mã phiếu 43 ký tự) bấm "Gửi lại link": gửi qua SMS và email của lịch hẹn, không hỏi
     * thêm gì; cùng giới hạn số lần với {@link #khach}. Mã phiếu không có: 404.
     */
    GuiLaiLienKetResponse khachTheoPhieu(String maPhieuKham, String diaChiIp);

    /**
     * Khách mở phiếu khám: mã tra cứu + 4 số cuối SĐT khớp thì trả mã phiếu khám của lịch hẹn mới nhất trong chuỗi đổi
     * lịch. Mã không có và 4 số cuối sai cùng trả 404 với 1 câu; chỉ lần sai bị đếm giới hạn (theo mã và theo IP).
     */
    TraCuuPhieuKhamResponse khachTraCuu(TraCuuPhieuKhamRequest request, String diaChiIp);

    /** Lịch hẹn của bác sĩ đang đăng nhập mà người khám / người giám hộ có số CCCD này (tối đa 50, mới nhất trước). */
    List<LichHenTrongCaResponse> bacSiTimTheoCccd(Long idTaiKhoan, String cccd);

}
