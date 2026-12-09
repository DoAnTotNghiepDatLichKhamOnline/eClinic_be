package iuh.fit.se.eclinic.booking.controller;

import java.time.LocalDate;
import java.util.List;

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
import iuh.fit.se.eclinic.booking.dto.request.BoLocDanhGiaQuanTri;
import iuh.fit.se.eclinic.booking.dto.request.LyDoKiemDuyetDanhGiaRequest;
import iuh.fit.se.eclinic.booking.dto.request.TheoDoiDanhGiaRequest;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichSuDanhGiaResponse;
import iuh.fit.se.eclinic.booking.dto.response.TongQuanDanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.service.DanhGiaService;
import iuh.fit.se.eclinic.booking.service.KiemDuyetDanhGiaService;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;
import iuh.fit.se.eclinic.common.security.NguoiDungHienTai;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/**
 * Quản trị viên quản lý đánh giá của bệnh nhân: danh sách có bộ lọc, phân trang và tổng quan theo bộ lọc; ẩn / hiện lại
 * đánh giá kèm lý do (không sửa nội dung bệnh nhân viết); theo dõi xử lý đánh giá 1-2 sao kèm ghi chú nội bộ; lịch sử
 * các thao tác đó. {@code id} là id lịch hẹn mang đánh giá.
 */
@Tag(name = "Quản trị đánh giá", description = "Quản trị viên quản lý đánh giá của bệnh nhân: lọc theo bác sĩ, chuyên"
        + " khoa, mức sao, ngày gửi, từ khoá, hiển thị và theo dõi xử lý; tổng quan điểm trung bình và phân bố theo sao;"
        + " ẩn / hiện lại kèm lý do; theo dõi xử lý đánh giá 1-2 sao; lịch sử thao tác")
@RestController
@RequestMapping("/api/booking/quan-tri/danh-gia")
@PreAuthorize("hasRole('QUAN_TRI_VIEN')")
@RequiredArgsConstructor
public class QuanTriDanhGiaController {

    private final DanhGiaService danhGiaService;
    private final KiemDuyetDanhGiaService kiemDuyetDanhGiaService;

    @Operation(summary = "Đánh giá của bệnh nhân, mới nhất trước, phân trang. Lọc theo bác sĩ, chuyên khoa, mức sao"
            + " (soSao=1,2: chỉ đánh giá 1-2 sao), ngày gửi đánh giá [tuNgay, denNgay] (tính cả 2 ngày) và từ khoá"
            + " (nhận xét, tên bệnh nhân, mã tra cứu ECL-...); daAn=true/false: đã ẩn / đang hiển thị; trangThaiTheoDoi:"
            + " chỉ đánh giá 1-2 sao có trạng thái này (CHUA_XU_LY gồm cả đánh giá chưa ai cập nhật)")
    @GetMapping
    public PhanHoiApi<TrangDuLieu<DanhGiaQuanTriResponse>> danhSach(
            @RequestParam(required = false) Long idBacSi,
            @RequestParam(required = false) Long idChuyenKhoa,
            @RequestParam(required = false) List<@Min(1) @Max(5) Integer> soSao,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            @RequestParam(required = false) @Size(max = 100) String tuKhoa,
            @RequestParam(required = false) Boolean daAn,
            @RequestParam(required = false) TrangThaiTheoDoiDanhGia trangThaiTheoDoi,
            @RequestParam(defaultValue = "0") @Min(0) int trang,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int kichThuoc) {
        return PhanHoiApi.ok(danhGiaService.choQuanTri(
                new BoLocDanhGiaQuanTri(idBacSi, idChuyenKhoa, tuNgay, denNgay, tuKhoa, daAn, trangThaiTheoDoi), soSao,
                trang, kichThuoc));
    }

    @Operation(summary = "Tổng quan đánh giá theo cùng bộ lọc với danh sách nhưng không lọc mức sao: điểm trung bình,"
            + " số đánh giá, số đánh giá theo từng mức sao 1..5, số đánh giá 1-2 sao, số đánh giá đã ẩn (soDaAn) và số"
            + " đánh giá 1-2 sao chưa xử lý (soChuaXuLy). Ngày là ngày gửi đánh giá, tính cả 2 đầu")
    @GetMapping("/tong-quan")
    public PhanHoiApi<TongQuanDanhGiaQuanTriResponse> tongQuan(
            @RequestParam(required = false) Long idBacSi,
            @RequestParam(required = false) Long idChuyenKhoa,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            @RequestParam(required = false) @Size(max = 100) String tuKhoa,
            @RequestParam(required = false) Boolean daAn,
            @RequestParam(required = false) TrangThaiTheoDoiDanhGia trangThaiTheoDoi) {
        return PhanHoiApi.ok(danhGiaService.tongQuanChoQuanTri(
                new BoLocDanhGiaQuanTri(idBacSi, idChuyenKhoa, tuNgay, denNgay, tuKhoa, daAn, trangThaiTheoDoi)));
    }

    @Operation(summary = "Ẩn đánh giá khỏi điểm, số đánh giá công khai và trang của bác sĩ, kèm lý do (bắt buộc, tối đa"
            + " 500 ký tự). Nội dung bệnh nhân viết không đổi; bệnh nhân vẫn thấy đánh giá của mình. Không có đánh giá"
            + " -> 404 KHONG_TIM_THAY; đã bị ẩn -> 409 DU_LIEU_DA_THAY_DOI; thiếu lý do -> 400")
    @PostMapping("/{id}/an")
    public PhanHoiApi<DanhGiaQuanTriResponse> an(@PathVariable Long id,
            @Valid @RequestBody LyDoKiemDuyetDanhGiaRequest request) {
        return PhanHoiApi.ok(kiemDuyetDanhGiaService.an(NguoiDungHienTai.layIdTaiKhoan(), id, request.lyDo()),
                "thanhCong.anDanhGia");
    }

    @Operation(summary = "Hiện lại đánh giá đã ẩn, kèm lý do (bắt buộc). Không có đánh giá -> 404 KHONG_TIM_THAY; đang"
            + " hiển thị -> 409 DU_LIEU_DA_THAY_DOI; thiếu lý do -> 400")
    @PostMapping("/{id}/hien-lai")
    public PhanHoiApi<DanhGiaQuanTriResponse> hienLai(@PathVariable Long id,
            @Valid @RequestBody LyDoKiemDuyetDanhGiaRequest request) {
        return PhanHoiApi.ok(kiemDuyetDanhGiaService.hienLai(NguoiDungHienTai.layIdTaiKhoan(), id, request.lyDo()),
                "thanhCong.hienLaiDanhGia");
    }

    @Operation(summary = "Theo dõi xử lý đánh giá 1-2 sao: trạng thái CHUA_XU_LY | DA_LIEN_HE | DA_XU_LY và ghi chú nội"
            + " bộ (tối đa 1000 ký tự, rỗng = xoá; chỉ quản trị viên thấy). Lưu sau thắng; không đổi gì thì không ghi"
            + " lịch sử. Không có đánh giá -> 404; đánh giá 3-5 sao -> 400 DU_LIEU_KHONG_HOP_LE")
    @PutMapping("/{id}/theo-doi")
    public PhanHoiApi<DanhGiaQuanTriResponse> capNhatTheoDoi(@PathVariable Long id,
            @Valid @RequestBody TheoDoiDanhGiaRequest request) {
        return PhanHoiApi.ok(kiemDuyetDanhGiaService.capNhatTheoDoi(NguoiDungHienTai.layIdTaiKhoan(), id, request),
                "thanhCong.capNhatTheoDoiDanhGia");
    }

    @Operation(summary = "Lịch sử ẩn / hiện lại / theo dõi xử lý của đánh giá, mới nhất trước. Không có đánh giá -> 404")
    @GetMapping("/{id}/lich-su")
    public PhanHoiApi<List<LichSuDanhGiaResponse>> lichSu(@PathVariable Long id) {
        return PhanHoiApi.ok(kiemDuyetDanhGiaService.lichSu(id));
    }
}
