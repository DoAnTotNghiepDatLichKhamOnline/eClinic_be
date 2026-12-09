package iuh.fit.se.eclinic.booking.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import iuh.fit.se.eclinic.booking.dto.request.XuLyYeuCauRequest;
import iuh.fit.se.eclinic.booking.dto.response.KetQuaXuLyNhomResponse;
import iuh.fit.se.eclinic.booking.dto.response.YeuCauDoiLichResponse;
import iuh.fit.se.eclinic.booking.service.YeuCauDoiLichService;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.enums.TrangThaiYeuCau;
import iuh.fit.se.eclinic.common.security.NguoiDungHienTai;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/** Quản trị viên xem và xử lý yêu cầu đổi ca, xin nghỉ của bác sĩ. */
@Tag(name = "Quản trị yêu cầu đổi lịch", description = "SCHED-03: duyệt / từ chối yêu cầu đổi ca, xin nghỉ")
@RestController
@RequestMapping("/api/booking/quan-tri/yeu-cau-doi-lich")
@PreAuthorize("hasRole('QUAN_TRI_VIEN')")
@RequiredArgsConstructor
public class QuanTriYeuCauDoiLichController {

    private final YeuCauDoiLichService yeuCauDoiLichService;

    @Operation(summary = "Yêu cầu của mọi bác sĩ, gửi sớm nhất trước. Mặc định trangThai=CHO_DUYET: chỉ yêu cầu còn duyệt"
            + " được (ca chưa bắt đầu); quaHan=true: chỉ yêu cầu quá hạn duyệt (ca / ca mong muốn đã bắt đầu, chỉ còn từ"
            + " chối được); quaHan chỉ áp dụng với trạng thái đang chờ. tatCa=true: mọi trạng thái. Mỗi dòng kèm ca, số"
            + " lượt đã có người đặt của ca và cờ quaHanDuyet")
    @GetMapping
    public PhanHoiApi<TrangDuLieu<YeuCauDoiLichResponse>> danhSach(
            @RequestParam(defaultValue = "CHO_DUYET") TrangThaiYeuCau trangThai,
            @RequestParam(defaultValue = "false") boolean quaHan,
            @RequestParam(defaultValue = "false") boolean tatCa,
            @RequestParam(defaultValue = "0") @Min(0) int trang,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int kichThuoc) {
        return PhanHoiApi.ok(yeuCauDoiLichService.danhSach(tatCa ? null : trangThai, quaHan, trang, kichThuoc));
    }

    @Operation(summary = "Duyệt: xin nghỉ thì hủy ca; đổi ca thì đổi phòng tại chỗ hoặc hủy ca cũ và xếp ca mới; nhường ca thì"
            + " chuyển ca và lịch hẹn sang bác sĩ nhận. Ca / ca mong muốn đã bắt đầu -> 409 YEU_CAU_QUA_HAN_DUYET (chỉ"
            + " còn từ chối được). Ca mới / bác sĩ nhận trùng giờ, vượt giờ làm tuần -> 409 TRUNG_LICH_LAM_VIEC /"
            + " VUOT_GIO_LAM_TUAN, yêu cầu vẫn chờ duyệt. Nhường ca chưa được đồng ý -> 409 YEU_CAU_CHO_DONG_NGHIEP")
    @PostMapping("/{id}/duyet")
    public PhanHoiApi<YeuCauDoiLichResponse> duyet(@PathVariable Long id,
            @Valid @RequestBody(required = false) XuLyYeuCauRequest request) {
        return PhanHoiApi.ok(yeuCauDoiLichService.duyet(NguoiDungHienTai.layIdTaiKhoan(), id,
                request == null ? null : request.ghiChu()), "thanhCong.duyetYeuCau");
    }

    @Operation(summary = "Duyệt cả nhóm xin nghỉ nhiều ca: hủy các ca của mọi yêu cầu còn chờ duyệt; yêu cầu quá hạn duyệt (ca"
            + " đã bắt đầu) thì bỏ qua (liệt kê trong boQua), bỏ qua hết -> 409 YEU_CAU_QUA_HAN_DUYET. Bác sĩ được báo 1"
            + " lần")
    @PostMapping("/nhom/{maNhom}/duyet")
    public PhanHoiApi<KetQuaXuLyNhomResponse> duyetNhom(@PathVariable String maNhom,
            @Valid @RequestBody(required = false) XuLyYeuCauRequest request) {
        return PhanHoiApi.ok(yeuCauDoiLichService.duyetNhom(NguoiDungHienTai.layIdTaiKhoan(), maNhom,
                request == null ? null : request.ghiChu()), "thanhCong.duyetNhom");
    }

    @Operation(summary = "Từ chối cả nhóm xin nghỉ nhiều ca (mọi yêu cầu còn chờ duyệt), bắt buộc có ghi chú")
    @PostMapping("/nhom/{maNhom}/tu-choi")
    public PhanHoiApi<KetQuaXuLyNhomResponse> tuChoiNhom(@PathVariable String maNhom,
            @Valid @RequestBody(required = false) XuLyYeuCauRequest request) {
        return PhanHoiApi.ok(yeuCauDoiLichService.tuChoiNhom(NguoiDungHienTai.layIdTaiKhoan(), maNhom,
                request == null ? null : request.ghiChu()), "thanhCong.tuChoiNhom");
    }

    @Operation(summary = "Từ chối, bắt buộc có ghi chú")
    @PostMapping("/{id}/tu-choi")
    public PhanHoiApi<YeuCauDoiLichResponse> tuChoi(@PathVariable Long id,
            @Valid @RequestBody(required = false) XuLyYeuCauRequest request) {
        return PhanHoiApi.ok(yeuCauDoiLichService.tuChoi(NguoiDungHienTai.layIdTaiKhoan(), id,
                request == null ? null : request.ghiChu()), "thanhCong.tuChoiYeuCau");
    }

}
