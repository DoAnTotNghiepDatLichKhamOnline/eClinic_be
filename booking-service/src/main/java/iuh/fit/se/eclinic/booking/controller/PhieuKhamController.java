package iuh.fit.se.eclinic.booking.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import iuh.fit.se.eclinic.booking.dto.request.DoiLichRequest;
import iuh.fit.se.eclinic.booking.dto.request.HuyLichRequest;
import iuh.fit.se.eclinic.booking.dto.request.TraCuuPhieuKhamRequest;
import iuh.fit.se.eclinic.booking.dto.response.DatLichResponse;
import iuh.fit.se.eclinic.booking.dto.response.GuiLaiLienKetResponse;
import iuh.fit.se.eclinic.booking.dto.response.PhieuKhamResponse;
import iuh.fit.se.eclinic.booking.dto.response.TraCuuPhieuKhamResponse;
import iuh.fit.se.eclinic.booking.service.CapLaiLienKetService;
import iuh.fit.se.eclinic.booking.service.GioiHanDatLichService;
import iuh.fit.se.eclinic.booking.service.HuyDoiLichService;
import iuh.fit.se.eclinic.booking.service.PhieuKhamService;
import iuh.fit.se.eclinic.booking.service.PhieuKhamService.TepIcs;
import iuh.fit.se.eclinic.booking.util.TepTaiVe;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import iuh.fit.se.eclinic.common.util.DiaChiIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/** Phiếu khám và mã QR, tra bằng mã ngẫu nhiên trả về khi đặt lịch. */
@Tag(name = "Phiếu khám", description = "BOOK-05, BOOK-06: xem phiếu khám và mã QR bằng mã phiếu khám")
@RestController
@RequestMapping("/api/booking/phieu-kham")
@RequiredArgsConstructor
public class PhieuKhamController {

    private static final String TEN_TEP_QR = "phieu-kham-qr.png";
    private static final MediaType LICH = new MediaType("text", "calendar", StandardCharsets.UTF_8);

    private final PhieuKhamService phieuKhamService;
    private final HuyDoiLichService huyDoiLichService;
    private final GioiHanDatLichService gioiHanDatLichService;
    private final CapLaiLienKetService capLaiLienKetService;

    @Operation(summary = "Phiếu khám: số thứ tự, giờ khám dự kiến, bác sĩ, phòng, trạng thái; CCCD và SĐT đã che")
    @GetMapping("/{maPhieuKham}")
    public PhanHoiApi<PhieuKhamResponse> xem(@PathVariable String maPhieuKham) {
        return PhanHoiApi.ok(phieuKhamService.xem(maPhieuKham));
    }

    @Operation(summary = "Mở phiếu khám bằng maTraCuu + bonSoCuoi (4 số cuối SĐT liên hệ lúc đặt; có người giám hộ: SĐT"
            + " người giám hộ): trả maPhieuKham của lịch hẹn mới nhất (lịch đã đổi: phiếu của lịch mới). Mã không có và"
            + " 4 số cuối sai cùng 404 KHONG_TIM_THAY với 1 câu. Chỉ lần sai bị đếm: sai 5 lần mỗi mã hoặc 20 lần mỗi IP"
            + " trong 15 phút -> 429 GUI_LAI_QUA_NHANH kèm số phút còn lại, kể cả khi lần này nhập đúng")
    @PostMapping("/tra-cuu")
    public PhanHoiApi<TraCuuPhieuKhamResponse> traCuu(@Valid @RequestBody TraCuuPhieuKhamRequest request,
            HttpServletRequest httpRequest) {
        return PhanHoiApi.ok(capLaiLienKetService.khachTraCuu(request, DiaChiIp.cua(httpRequest)));
    }

    @Operation(summary = "Gửi lại link phiếu khám qua SMS và email của lịch hẹn (kênh nào có thì gửi), không cần nhập gì"
            + " thêm vì đã có mã phiếu khám. Trả SĐT / email đã che đã gửi tới. Cùng giới hạn với cấp lại liên kết:"
            + " vượt -> 429 GUI_LAI_QUA_NHANH")
    @PostMapping("/{maPhieuKham}/gui-lai-lien-ket")
    public PhanHoiApi<GuiLaiLienKetResponse> guiLaiLienKet(@PathVariable String maPhieuKham,
            HttpServletRequest httpRequest) {
        return PhanHoiApi.ok(capLaiLienKetService.khachTheoPhieu(maPhieuKham, DiaChiIp.cua(httpRequest)),
                "thanhCong.capLaiLienKet.phieuKham");
    }

    @Operation(summary = "Hủy lịch hẹn bằng link phiếu khám (mã phiếu 43 ký tự là đủ, không hỏi lại SĐT; soDienThoai bị"
            + " bỏ qua); lý do không bắt buộc; email + SMS xác nhận gửi tới chủ lịch; số lần gọi từ 1 IP bị giới hạn")
    @PostMapping("/{maPhieuKham}/huy")
    public PhanHoiApi<PhieuKhamResponse> huy(@PathVariable String maPhieuKham,
            @Valid @RequestBody HuyLichRequest request, HttpServletRequest httpRequest) {
        gioiHanDatLichService.ghiNhan(DiaChiIp.cua(httpRequest));
        return PhanHoiApi.ok(huyDoiLichService.huyTheoPhieu(maPhieuKham, request), "thanhCong.huyLichHen");
    }

    @Operation(summary = "Đổi lịch hẹn bằng link phiếu khám (không hỏi lại SĐT) sang khung giờ khác: trả lịch mới (đã xác"
            + " nhận) với phiếu khám mới; số lần gọi từ 1 địa chỉ IP bị giới hạn")
    @PostMapping("/{maPhieuKham}/doi-lich")
    @ResponseStatus(HttpStatus.CREATED)
    public PhanHoiApi<DatLichResponse> doiLich(@PathVariable String maPhieuKham,
            @Valid @RequestBody DoiLichRequest request, HttpServletRequest httpRequest) {
        gioiHanDatLichService.ghiNhan(DiaChiIp.cua(httpRequest));
        return PhanHoiApi.ok(huyDoiLichService.doiTheoPhieu(maPhieuKham, request), "thanhCong.doiLich");
    }

    @Operation(summary = "Tệp lịch .ics của lịch hẹn để thêm vào ứng dụng lịch (Google Calendar, Outlook, điện thoại):"
            + " giờ khám, bác sĩ, phòng, mã tra cứu, link phiếu khám; lịch đã hủy / đã đổi đi thì sự kiện ở trạng thái"
            + " CANCELLED. Không có họ tên, SĐT, CCCD")
    @GetMapping("/{maPhieuKham}/lich.ics")
    public ResponseEntity<byte[]> tepLich(@PathVariable String maPhieuKham) {
        TepIcs tep = phieuKhamService.taoTepLich(maPhieuKham);
        return TepTaiVe.taiVe(tep.noiDung().getBytes(StandardCharsets.UTF_8), tep.tenTep(), LICH);
    }

    /** Không khai báo {@code produces = image/png} để lỗi vẫn trả về JSON của PhanHoiApi. */
    @Operation(summary = "Ảnh PNG mã QR chứa link phiếu khám; taiVe=true để trình duyệt lưu thành tệp")
    @GetMapping("/{maPhieuKham}/qr")
    public ResponseEntity<byte[]> qr(@PathVariable String maPhieuKham,
            @RequestParam(required = false) @Min(100) @Max(1000) Integer kichThuoc,
            @RequestParam(defaultValue = "false") boolean taiVe) {
        byte[] anh = phieuKhamService.taoQr(maPhieuKham, kichThuoc);
        ResponseEntity.BodyBuilder phanHoi = ResponseEntity.ok().contentType(MediaType.IMAGE_PNG);
        if (taiVe) {
            phanHoi.header(HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment().filename(TEN_TEP_QR).build().toString());
        }
        return phanHoi.body(anh);
    }

}
