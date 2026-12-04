package iuh.fit.se.eclinic.booking.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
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
import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.request.TuChoiLienKetRequest;
import iuh.fit.se.eclinic.booking.dto.response.HoSoBenhNhanDongResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoBenhNhanQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoChoXacMinhResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoKhamResponse;
import iuh.fit.se.eclinic.booking.dto.response.LanKhamQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichHenTrongCaResponse;
import iuh.fit.se.eclinic.booking.dto.response.YeuCauGopHoSoResponse;
import iuh.fit.se.eclinic.booking.service.GopHoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.HoSoKhamService;
import iuh.fit.se.eclinic.booking.service.KetQuaSuaHoSo;
import iuh.fit.se.eclinic.booking.service.LienKetHoSoService;
import iuh.fit.se.eclinic.booking.service.QuanLyHoSoBenhNhanService;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.security.NguoiDungHienTai;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/** Quản trị viên xem / sửa hồ sơ bệnh nhân, xác minh liên kết hồ sơ với tài khoản và duyệt gộp hồ sơ trùng CCCD. */
@Tag(name = "Quản trị hồ sơ bệnh nhân", description = "Xác minh liên kết hồ sơ với tài khoản, xem / sửa hồ sơ bệnh nhân (quản trị viên)")
@RestController
@RequestMapping("/api/booking/quan-tri/ho-so-benh-nhan")
@PreAuthorize("hasRole('QUAN_TRI_VIEN')")
@RequiredArgsConstructor
public class QuanTriHoSoBenhNhanController {

    private final LienKetHoSoService lienKetHoSoService;
    private final QuanLyHoSoBenhNhanService quanLyHoSoBenhNhanService;
    private final GopHoSoBenhNhanService gopHoSoBenhNhanService;
    private final HoSoKhamService hoSoKhamService;

    @Operation(summary = "Danh sách hồ sơ bệnh nhân (phân trang, hồ sơ mới tạo trước, số CCCD chỉ còn 4 số cuối); từ khoá"
            + " so với họ tên, số điện thoại, số bảo hiểm y tế, đủ 12 số CCCD, hoặc mã người bệnh BN... (kể cả mã cũ của hồ"
            + " sơ đã gộp); lọc theo trạng thái liên kết")
    @GetMapping
    public PhanHoiApi<TrangDuLieu<HoSoBenhNhanDongResponse>> danhSach(
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) TrangThaiLienKet trangThaiLienKet,
            @RequestParam(defaultValue = "0") @Min(0) int trang,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int kichThuoc) {
        return PhanHoiApi.ok(quanLyHoSoBenhNhanService.danhSach(tuKhoa, trangThaiLienKet, trang, kichThuoc));
    }

    @Operation(summary = "Lịch hẹn của 1 hồ sơ bệnh nhân (phân trang, mọi trạng thái, giờ khám muộn nhất trước), không có"
            + " chẩn đoán / đơn thuốc")
    @GetMapping("/{id}/lich-hen")
    public PhanHoiApi<TrangDuLieu<LichHenTrongCaResponse>> lichHen(@PathVariable Long id,
            @RequestParam(defaultValue = "0") @Min(0) int trang,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int kichThuoc) {
        return PhanHoiApi.ok(quanLyHoSoBenhNhanService.lichHen(id, trang, kichThuoc));
    }

    @Operation(summary = "Các lượt đã khám xong của 1 hồ sơ bệnh nhân, mới nhất trước, kèm kết quả khám; lọc bác sĩ,"
            + " chuyên khoa, khoảng ngày")
    @GetMapping("/{id}/lan-kham")
    public PhanHoiApi<TrangDuLieu<HoSoKhamResponse.LanKham>> lanKham(@PathVariable Long id,
            @RequestParam(required = false) Long idBacSi,
            @RequestParam(required = false) Long idChuyenKhoa,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            @RequestParam(defaultValue = "0") @Min(0) int trang,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int kichThuoc) {
        return PhanHoiApi.ok(hoSoKhamService.lanKhamChoQuanTri(id, idBacSi, idChuyenKhoa, tuNgay, denNgay, trang,
                kichThuoc));
    }

    @Operation(summary = "Chi tiết 1 lượt đã khám của hồ sơ: lịch hẹn, hồ sơ bệnh nhân, kết quả khám (null nếu bác sĩ"
            + " chưa nhập), id lượt khám cũ hơn / mới hơn; 404 nếu lượt khám chưa hoàn thành hoặc không thuộc hồ sơ")
    @GetMapping("/{id}/lan-kham/{idLichHen}")
    public PhanHoiApi<LanKhamQuanTriResponse> lanKhamChiTiet(@PathVariable Long id, @PathVariable Long idLichHen) {
        return PhanHoiApi.ok(hoSoKhamService.lanKhamChiTietChoQuanTri(id, idLichHen));
    }

    @Operation(summary = "Hồ sơ bệnh nhân đang chờ xác minh liên kết với tài khoản, cũ nhất trước, phân trang")
    @GetMapping("/cho-xac-minh")
    public PhanHoiApi<TrangDuLieu<HoSoChoXacMinhResponse>> choXacMinh(
            @RequestParam(defaultValue = "0") @Min(0) int trang,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int kichThuoc) {
        return PhanHoiApi.ok(lienKetHoSoService.choXacMinh(trang, kichThuoc));
    }

    @Operation(summary = "Duyệt: hồ sơ thuộc về tài khoản đang chờ (409 nếu hồ sơ không ở trạng thái chờ xác minh)")
    @PostMapping("/{id}/duyet")
    public PhanHoiApi<Void> duyet(@PathVariable Long id) {
        lienKetHoSoService.duyet(id);
        return PhanHoiApi.ok(null, "thanhCong.lienKetHoSo");
    }

    @Operation(summary = "Từ chối: hồ sơ trở lại chưa liên kết, tài khoản này không được tự liên kết lại hồ sơ đó")
    @PostMapping("/{id}/tu-choi")
    public PhanHoiApi<Void> tuChoi(@PathVariable Long id,
            @Valid @RequestBody(required = false) TuChoiLienKetRequest request) {
        lienKetHoSoService.tuChoi(id, request == null ? null : request.lyDo());
        return PhanHoiApi.ok(null, "thanhCong.tuChoiLienKetHoSo");
    }

    @Operation(summary = "Xem 1 hồ sơ bệnh nhân (số CCCD không che), id lấy từ idHoSoBenhNhan của lịch hẹn")
    @GetMapping("/{id}")
    public PhanHoiApi<HoSoBenhNhanQuanTriResponse> xem(@PathVariable Long id) {
        return PhanHoiApi.ok(quanLyHoSoBenhNhanService.xem(id));
    }

    @Operation(summary = "Sửa hồ sơ bệnh nhân sau khi đối chiếu giấy tờ. Hồ sơ chưa có CCCD: số CCCD đã thuộc hồ sơ"
            + " khác thì gộp hồ sơ này vào hồ sơ đó và trả về hồ sơ đó (id khác id đã gửi), hoặc thêm yêu cầu gộp chờ"
            + " duyệt khi cả 2 hồ sơ có tài khoản. Hồ sơ đã có CCCD: sửa được sang số chưa thuộc hồ sơ nào, không bao giờ"
            + " tự gộp (409 CCCD_DA_CO_HO_SO nếu số mới đã thuộc hồ sơ khác)")
    @PutMapping("/{id}")
    public PhanHoiApi<HoSoBenhNhanQuanTriResponse> sua(@PathVariable Long id,
            @Valid @RequestBody SuaHoSoBenhNhanRequest request) {
        KetQuaSuaHoSo ketQua = quanLyHoSoBenhNhanService.sua(id, request, NguoiDungHienTai.layIdTaiKhoan(),
                LoaiNguoiThucHien.QUAN_TRI_VIEN, null);
        return PhanHoiApi.ok(quanLyHoSoBenhNhanService.xem(ketQua.idHoSoBenhNhan()), ketQua.ketQuaGop().thongDiep());
    }

    @Operation(summary = "Yêu cầu gộp 2 hồ sơ trùng CCCD (2 hồ sơ thuộc 2 tài khoản khác nhau) đang chờ duyệt, cũ nhất"
            + " trước, phân trang; số CCCD chỉ còn 4 số cuối")
    @GetMapping("/gop-cho-duyet")
    public PhanHoiApi<TrangDuLieu<YeuCauGopHoSoResponse>> gopChoDuyet(
            @RequestParam(defaultValue = "0") @Min(0) int trang,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int kichThuoc) {
        return PhanHoiApi.ok(gopHoSoBenhNhanService.choDuyet(trang, kichThuoc));
    }

    @Operation(summary = "Duyệt gộp: hồ sơ chưa có CCCD gộp vào hồ sơ đang giữ số CCCD, hồ sơ giữ giữ tài khoản của nó,"
            + " tài khoản của hồ sơ bị gộp không còn hồ sơ (409 nếu yêu cầu đã xử lý hoặc 2 hồ sơ đã đổi)")
    @PostMapping("/gop/{id}/duyet")
    public PhanHoiApi<Void> duyetGop(@PathVariable Long id) {
        gopHoSoBenhNhanService.duyet(id, NguoiDungHienTai.layIdTaiKhoan());
        return PhanHoiApi.ok(null, "thanhCong.duyetGopHoSoBenhNhan");
    }

    @Operation(summary = "Từ chối gộp: 2 hồ sơ giữ nguyên, lý do không bắt buộc (409 nếu yêu cầu đã xử lý)")
    @PostMapping("/gop/{id}/tu-choi")
    public PhanHoiApi<Void> tuChoiGop(@PathVariable Long id,
            @Valid @RequestBody(required = false) TuChoiLienKetRequest request) {
        gopHoSoBenhNhanService.tuChoi(id, request == null ? null : request.lyDo(), NguoiDungHienTai.layIdTaiKhoan());
        return PhanHoiApi.ok(null, "thanhCong.tuChoiGopHoSoBenhNhan");
    }

}
