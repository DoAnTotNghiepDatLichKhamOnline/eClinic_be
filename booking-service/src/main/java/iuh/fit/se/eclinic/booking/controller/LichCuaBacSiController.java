package iuh.fit.se.eclinic.booking.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import iuh.fit.se.eclinic.booking.dto.request.BacSiHuyLichHenRequest;
import iuh.fit.se.eclinic.booking.dto.request.CapLaiLienKetRequest;
import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.response.CaLamViecResponse;
import iuh.fit.se.eclinic.booking.dto.response.CapLaiLienKetResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoKhamResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichHenTrongCaResponse;
import iuh.fit.se.eclinic.booking.service.BacSiHuyLichHenService;
import iuh.fit.se.eclinic.booking.service.CapLaiLienKetService;
import iuh.fit.se.eclinic.booking.service.HoSoKhamService;
import iuh.fit.se.eclinic.booking.service.KetQuaSuaBenhNhan;
import iuh.fit.se.eclinic.booking.service.LichLamViecService;
import iuh.fit.se.eclinic.booking.service.PdfLichLamViecService;
import iuh.fit.se.eclinic.booking.service.PdfLichLamViecService.TepPdf;
import iuh.fit.se.eclinic.booking.util.TepTaiVe;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import iuh.fit.se.eclinic.common.security.NguoiDungHienTai;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

/** Bác sĩ xem lịch làm việc, lịch hẹn của chính mình và xử lý hồ sơ bệnh nhân của lịch hẹn đó. */
@Tag(name = "Lịch của bác sĩ", description = "SCHED-04: bác sĩ xem lịch làm việc, lịch hẹn, hồ sơ khám của bệnh nhân")
@RestController
@RequestMapping("/api/booking/bac-si/toi")
@PreAuthorize("hasRole('BAC_SI')")
@RequiredArgsConstructor
public class LichCuaBacSiController {

    private final LichLamViecService lichLamViecService;
    private final HoSoKhamService hoSoKhamService;
    private final BacSiHuyLichHenService bacSiHuyLichHenService;
    private final PdfLichLamViecService pdfLichLamViecService;
    private final CapLaiLienKetService capLaiLienKetService;

    @Operation(summary = "Các ca làm việc của tôi trong khoảng ngày (tối đa 42 ngày, kể cả ca đã huỷ) kèm số lượt đã đặt")
    @GetMapping("/lich-lam-viec")
    public PhanHoiApi<List<CaLamViecResponse>> lichLamViec(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return PhanHoiApi.ok(lichLamViecService.lichCuaBacSi(NguoiDungHienTai.layIdTaiKhoan(), tuNgay, denNgay));
    }

    // Không khai báo produces để lỗi vẫn trả về JSON
    @Operation(summary = "Tải bản in PDF lịch làm việc của tôi trong khoảng ngày (tối đa 42 ngày, chỉ ca còn hoạt động),"
            + " chữ theo ngôn ngữ của request")
    @GetMapping("/lich-lam-viec/pdf")
    public ResponseEntity<byte[]> pdfLichLamViec(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        TepPdf tep = pdfLichLamViecService.cuaToi(NguoiDungHienTai.layIdTaiKhoan(), tuNgay, denNgay);
        return TepTaiVe.taiVe(tep.noiDung(), tep.tenTep(), MediaType.APPLICATION_PDF);
    }

    @Operation(summary = "Tra 1 lịch hẹn của tôi theo mã tra cứu ngắn (ECL-...), mã lượt khám (LK-...), mã phiếu khám,"
            + " mã sổ khám, mã người bệnh (BN...) / token QR hồ sơ, hoặc link chứa các mã này (quét QR). Mã người bệnh:"
            + " lịch đã xác nhận hôm nay, rồi lịch sắp tới, rồi lịch gần nhất của tôi với người bệnh đó")
    @GetMapping("/lich-hen/tra-cuu")
    public PhanHoiApi<LichHenTrongCaResponse> traCuuLichHen(@RequestParam String ma) {
        return PhanHoiApi.ok(lichLamViecService.traCuuLichHen(NguoiDungHienTai.layIdTaiKhoan(), ma));
    }

    @Operation(summary = "Lịch hẹn của tôi với người bệnh của 1 phiếu khám (mã phiếu khám 43 ký tự, kể cả phiếu của bác sĩ"
            + " khác), chọn như mã người bệnh: lịch đã xác nhận hôm nay, rồi lịch sắp tới, rồi lịch gần nhất. Chỉ trả lịch"
            + " hẹn của tôi, không bao giờ trả lịch hẹn của bác sĩ khác. Mã sai dạng, không có phiếu khám hoặc tôi không có"
            + " lịch hẹn với người bệnh đó -> 404")
    @GetMapping("/lich-hen/tra-cuu/cung-benh-nhan")
    public PhanHoiApi<LichHenTrongCaResponse> lichHenCuaToiCungBenhNhan(@RequestParam String maPhieuKham) {
        return PhanHoiApi.ok(
                lichLamViecService.lichHenCuaToiCungBenhNhan(NguoiDungHienTai.layIdTaiKhoan(), maPhieuKham));
    }

    @Operation(summary = "Lịch hẹn của tôi trong 1 ngày (mặc định hôm nay) theo giờ khám, mọi trạng thái, kèm thông tin"
            + " bệnh nhân; lọc theo ca, số thứ tự, họ tên bệnh nhân (không xét dấu, hoa/thường)")
    @GetMapping("/lich-hen")
    public PhanHoiApi<List<LichHenTrongCaResponse>> lichHen(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
            @RequestParam(required = false) Long idLichLamViec,
            @RequestParam(required = false) Integer soThuTu,
            @RequestParam(required = false) String tuKhoa) {
        return PhanHoiApi.ok(lichLamViecService.lichHenCuaBacSiTheoNgay(NguoiDungHienTai.layIdTaiKhoan(), ngay,
                idLichLamViec, soThuTu, tuKhoa));
    }

    @Operation(summary = "Lịch hẹn của tôi theo khoảng ngày (tối đa 42 ngày, mọi trạng thái, theo giờ khám) cho màn hình"
            + " lịch")
    @GetMapping("/lich-hen/lich")
    public PhanHoiApi<List<LichHenTrongCaResponse>> lichHenTheoKhoang(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return PhanHoiApi.ok(lichLamViecService.lichHenCuaBacSiTrongKhoang(NguoiDungHienTai.layIdTaiKhoan(), tuNgay,
                denNgay));
    }

    @Operation(summary = "Hủy 1 lịch hẹn đã xác nhận của tôi (trước giờ khám), bắt buộc có lý do; lượt khám được mở lại"
            + " cho người khác đặt, bệnh nhân được báo và đọc được lý do trên phiếu khám")
    @PostMapping("/lich-hen/{id}/huy")
    public PhanHoiApi<LichHenTrongCaResponse> huy(@PathVariable Long id,
            @Valid @RequestBody BacSiHuyLichHenRequest request) {
        return PhanHoiApi.ok(bacSiHuyLichHenService.huy(NguoiDungHienTai.layIdTaiKhoan(), id, request.lyDo()),
                "thanhCong.bacSiHuyLichHen");
    }

    @Operation(summary = "Hồ sơ khám của bệnh nhân theo mã tra cứu ngắn (ECL-...), mã lượt khám (LK-...), mã phiếu khám,"
            + " mã sổ khám, mã người bệnh (BN...) / token QR hồ sơ, hoặc link chứa các mã này (quét QR). Mã người bệnh:"
            + " lịch đã xác nhận hôm nay, rồi lịch sắp tới, rồi lịch gần nhất của tôi với người bệnh đó")
    @GetMapping("/lich-hen/tra-cuu/ho-so-kham")
    public PhanHoiApi<HoSoKhamResponse> hoSoKhamTheoMa(@RequestParam String ma) {
        return PhanHoiApi.ok(hoSoKhamService.theoMa(NguoiDungHienTai.layIdTaiKhoan(), ma));
    }

    @Operation(summary = "Hồ sơ khám của bệnh nhân từ 1 lịch hẹn của tôi: lịch hẹn, hồ sơ bệnh nhân, các lần khám trước")
    @GetMapping("/lich-hen/{id}/ho-so-kham")
    public PhanHoiApi<HoSoKhamResponse> hoSoKham(@PathVariable Long id) {
        return PhanHoiApi.ok(hoSoKhamService.theoLichHen(NguoiDungHienTai.layIdTaiKhoan(), id));
    }

    @Operation(summary = "Hồ sơ người bệnh đầy đủ (như trang /ho-so công khai: thông tin người bệnh, mọi lượt đã khám"
            + " xong kèm kết quả) của bệnh nhân của 1 lịch hẹn của tôi, mọi trạng thái, không cần 4 số cuối SĐT."
            + " maLuotKhamChon = mã lượt khám của lịch hẹn này nếu đã khám xong. Lịch hẹn của bác sĩ khác -> 404")
    @GetMapping("/lich-hen/{id}/ho-so-nguoi-benh")
    public PhanHoiApi<HoSoNguoiBenhResponse> hoSoNguoiBenh(@PathVariable Long id) {
        return PhanHoiApi.ok(hoSoKhamService.hoSoNguoiBenh(NguoiDungHienTai.layIdTaiKhoan(), id));
    }

    @Operation(summary = "Sửa hồ sơ bệnh nhân của 1 lịch hẹn của tôi sau khi đối chiếu giấy tờ. cccdGiamHo: CCCD người"
            + " giám hộ trên lịch hẹn, cho trẻ dưới 14 tuổi chưa có CCCD (400 nếu lịch hẹn không có người giám hộ). Hồ sơ"
            + " chưa có CCCD: số CCCD đã thuộc hồ sơ khác thì gộp hồ sơ này vào hồ sơ đó (hồ sơ khám trả về là hồ sơ đó),"
            + " hoặc gửi quản trị viên duyệt gộp khi cả 2 hồ sơ có tài khoản. Hồ sơ đã có CCCD: sửa được sang số chưa thuộc"
            + " hồ sơ nào, không bao giờ tự gộp (409 CCCD_DA_CO_HO_SO nếu số mới đã thuộc hồ sơ khác)")
    @PutMapping("/lich-hen/{id}/benh-nhan")
    public PhanHoiApi<HoSoKhamResponse> suaBenhNhan(@PathVariable Long id,
            @Valid @RequestBody SuaHoSoBenhNhanRequest request) {
        KetQuaSuaBenhNhan ketQua = hoSoKhamService.suaBenhNhan(NguoiDungHienTai.layIdTaiKhoan(), id, request);
        return PhanHoiApi.ok(ketQua.hoSoKham(), ketQua.ketQuaGop().thongDiep());
    }

    @Operation(summary = "Đã đối chiếu giấy tờ: bỏ đánh dấu cần đối chiếu của 1 lịch hẹn của tôi (gọi lại vẫn 200)")
    @PostMapping("/lich-hen/{id}/da-doi-chieu")
    public PhanHoiApi<Void> daDoiChieu(@PathVariable Long id) {
        hoSoKhamService.daDoiChieu(NguoiDungHienTai.layIdTaiKhoan(), id);
        return PhanHoiApi.ok(null, "thanhCong.doiChieuBenhNhan");
    }

    @Operation(summary = "Lịch hẹn của tôi (mọi trạng thái, tối đa 50, giờ khám muộn nhất trước) mà người khám hoặc người"
            + " giám hộ có số CCCD này: tìm lịch hẹn của người đến xin cấp lại liên kết")
    @GetMapping("/lich-hen/theo-cccd")
    public PhanHoiApi<List<LichHenTrongCaResponse>> lichHenTheoCccd(
            @RequestParam @Pattern(regexp = "\\d{12}", message = "{kiemTra.cccd.dinhDang}") String cccd) {
        return PhanHoiApi.ok(capLaiLienKetService.bacSiTimTheoCccd(NguoiDungHienTai.layIdTaiKhoan(), cccd));
    }

    @Operation(summary = "Cấp lại liên kết phiếu khám (PAT-03) cho 1 lịch hẹn của tôi, như quản trị viên: dùng lại mã cũ, lịch"
            + " hẹn hiện hành của chuỗi đổi lịch, đúng 1 trong 2: cccd của bệnh nhân / người giám hộ hoặc soDienThoai liên"
            + " hệ của lịch hẹn / của hồ sơ (sai -> 403 CCCD_KHONG_KHOP, cả 2 hoặc không có -> 400),"
            + " cachGui=EMAIL (409 KHONG_CO_EMAIL_NHAN khi không có email) hoặc MAN_HINH (trả mã + link để mở QR)."
            + " Lịch hẹn của bác sĩ khác -> 404")
    @PostMapping("/lich-hen/{id}/cap-lai-lien-ket")
    public PhanHoiApi<CapLaiLienKetResponse> capLaiLienKet(@PathVariable Long id,
            @Valid @RequestBody CapLaiLienKetRequest request) {
        return PhanHoiApi.ok(capLaiLienKetService.bacSi(NguoiDungHienTai.layIdTaiKhoan(), id, request),
                "thanhCong.capLaiLienKet");
    }

}
