package iuh.fit.se.eclinic.booking.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import iuh.fit.se.eclinic.booking.dto.request.HoSoCuaToiRequest;
import iuh.fit.se.eclinic.booking.dto.response.HoSoCuaToiResponse;
import iuh.fit.se.eclinic.booking.service.HoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.LienKetHoSoService;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import iuh.fit.se.eclinic.common.security.NguoiDungHienTai;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Bệnh nhân xem, tạo, sửa hồ sơ bệnh nhân của tài khoản mình. */
@Tag(name = "Hồ sơ bệnh nhân", description = "PAT-01: hồ sơ bệnh nhân của tài khoản đang đăng nhập")
@RestController
@RequestMapping("/api/booking/ho-so-benh-nhan")
@PreAuthorize("hasRole('BENH_NHAN')")
@RequiredArgsConstructor
public class HoSoBenhNhanController {

    private final HoSoBenhNhanService hoSoBenhNhanService;
    private final LienKetHoSoService lienKetHoSoService;

    @Operation(summary = "Xem hồ sơ bệnh nhân của tôi (404 nếu tài khoản chưa có hồ sơ)")
    @GetMapping("/cua-toi")
    public PhanHoiApi<HoSoCuaToiResponse> xemCuaToi() {
        Long idTaiKhoan = NguoiDungHienTai.layIdTaiKhoan();
        lienKetHoSoService.thuLienKet(idTaiKhoan);
        return PhanHoiApi.ok(hoSoBenhNhanService.xemCuaToi(idTaiKhoan));
    }

    @Operation(summary = "Tạo hồ sơ bệnh nhân của tôi (khi chưa có) hoặc sửa thông tin, số BHYT. Số CCCD đã ghi không đổi"
            + " được; hồ sơ chưa có CCCD thì thêm được: số chưa thuộc hồ sơ nào thì ghi luôn, số đã thuộc hồ sơ khác thì không"
            + " ghi mà gửi yêu cầu gộp chờ quản trị viên duyệt (cccdChoDuyet). Tạo mới bằng số CCCD đã có hồ sơ (đặt lịch như"
            + " khách): khớp họ tên và ngày sinh hoặc SĐT thì liên kết ngay, không khớp thì trả trangThaiLienKet CHO_XAC_MINH")
    @PutMapping("/cua-toi")
    public PhanHoiApi<HoSoCuaToiResponse> luuCuaToi(@Valid @RequestBody HoSoCuaToiRequest request) {
        HoSoCuaToiResponse ketQua = hoSoBenhNhanService.luuCuaToi(NguoiDungHienTai.layIdTaiKhoan(), request);
        boolean cccdChoDuyet = ketQua.cccd() == null && ketQua.cccdChoDuyet() != null && request.cccd() != null
                && !request.cccd().isBlank();
        return PhanHoiApi.ok(ketQua, cccdChoDuyet ? "thanhCong.luuHoSoBenhNhanCccdChoDuyet" : "thanhCong.luuHoSoBenhNhan");
    }

}
