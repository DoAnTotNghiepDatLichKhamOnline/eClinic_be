package iuh.fit.se.eclinic.booking.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import iuh.fit.se.eclinic.booking.dto.request.XemHoSoNguoiBenhRequest;
import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhTomTatResponse;
import iuh.fit.se.eclinic.booking.service.HoSoNguoiBenhService;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/** Hồ sơ người bệnh dùng chung, mở bằng mã người bệnh hoặc QR hồ sơ (không cần đăng nhập). */
@Tag(name = "Hồ sơ người bệnh", description = "Tóm tắt, hồ sơ đầy đủ (mọi lượt đã khám) và mã QR bằng mã người bệnh"
        + " BN…, token QR hồ sơ hoặc mã sổ khám cũ của 1 lượt khám")
@RestController
@RequestMapping("/api/booking/ho-so-nguoi-benh")
@RequiredArgsConstructor
public class HoSoNguoiBenhController {

    private static final String TEN_TEP_QR = "ho-so-nguoi-benh-qr.png";

    private final HoSoNguoiBenhService hoSoNguoiBenhService;

    @Operation(summary = "Tóm tắt hồ sơ: họ tên đã che, năm sinh, mã người bệnh, số lượt đã khám, ngày khám gần nhất."
            + " ma = mã người bệnh BN… (không phân biệt hoa thường), token QR hồ sơ, mã / token cũ của hồ sơ đã gộp, hoặc"
            + " mã sổ khám của 1 lượt (trả kèm maLuotKhamChon). Mã lượt khám LK-… một mình, mã sai / không có: 404."
            + " laChuHoSo=true khi JWT là tài khoản đã liên kết hồ sơ")
    @GetMapping("/{ma}")
    public PhanHoiApi<HoSoNguoiBenhTomTatResponse> tomTat(@PathVariable String ma) {
        return PhanHoiApi.ok(hoSoNguoiBenhService.tomTat(ma));
    }

    @Operation(summary = "Hồ sơ đầy đủ: thông tin người bệnh và mọi lượt đã khám xong (mới nhất trước) kèm kết quả khám."
            + " Chủ hồ sơ đăng nhập (tài khoản đã liên kết) không cần bonSoCuoi; người khác gửi 4 số cuối của 1 SĐT đã"
            + " dùng cho hồ sơ. Thiếu: 400; sai: 403 SO_DIEN_THOAI_KHONG_KHOP; sai 5 lần: 429 GUI_LAI_QUA_NHANH trong"
            + " 15 phút, kể cả khi nhập đúng. Mã như GET; LK-… một mình: 404")
    @PostMapping("/{ma}/xem")
    public PhanHoiApi<HoSoNguoiBenhResponse> xem(@PathVariable String ma,
            @Valid @RequestBody(required = false) XemHoSoNguoiBenhRequest request) {
        return PhanHoiApi.ok(hoSoNguoiBenhService.xem(ma, request == null ? null : request.bonSoCuoi()));
    }

    /** Không khai báo {@code produces = image/png} để lỗi vẫn trả về JSON của PhanHoiApi. */
    @Operation(summary = "Ảnh PNG mã QR chứa link hồ sơ người bệnh (theo token hiện tại của hồ sơ); taiVe=true để trình"
            + " duyệt lưu thành tệp. Mã như GET; LK-… một mình: 404")
    @GetMapping("/{ma}/qr")
    public ResponseEntity<byte[]> qr(@PathVariable String ma,
            @RequestParam(required = false) @Min(100) @Max(1000) Integer kichThuoc,
            @RequestParam(defaultValue = "false") boolean taiVe) {
        byte[] anh = hoSoNguoiBenhService.taoQr(ma, kichThuoc);
        ResponseEntity.BodyBuilder phanHoi = ResponseEntity.ok().contentType(MediaType.IMAGE_PNG);
        if (taiVe) {
            phanHoi.header(HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment().filename(TEN_TEP_QR).build().toString());
        }
        return phanHoi.body(anh);
    }

}
