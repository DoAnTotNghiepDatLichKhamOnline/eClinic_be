package iuh.fit.se.eclinic.catalog.dto.request;

import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.DO_DAI_Y;
import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.MA_NGON_NGU;
import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.MA_NGON_NGU_KHONG_HOP_LE;
import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.MOI_Y_KHONG_TRONG;
import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.MOI_Y_MOT_DONG;
import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.MOI_Y_TOI_DA;
import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.MOT_DONG;
import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.SO_NGON_NGU_TOI_DA;
import static iuh.fit.se.eclinic.catalog.dto.request.GioiHanHoSoBacSi.SO_Y_TOI_DA;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Thêm bác sĩ: tạo tài khoản và toàn bộ hồ sơ giới thiệu trong 1 bước. Mọi trường hồ sơ đều không bắt buộc.
 * Các trường hồ sơ chép nguyên ràng buộc của {@link CapNhatHoSoBacSiRequest} (ThemBacSiRequestTest giữ 2 bản khớp
 * nhau), để mọi lỗi dữ liệu bị chặn trước khi tạo tài khoản.
 */
public record ThemBacSiRequest(

        @NotBlank(message = "{kiemTra.hoTen.batBuoc}")
        @Size(max = 150, message = "{kiemTra.hoTen.toiDa}")
        String hoTen,

        @NotBlank(message = "{kiemTra.email.batBuoc}")
        @Email(message = "{kiemTra.email.dinhDang}")
        @Size(max = 255, message = "{kiemTra.email.toiDa}")
        String email,

        @Pattern(regexp = "^(0\\d{9})?$", message = "{kiemTra.soDienThoai.dinhDang}")
        String soDienThoai,

        @NotNull(message = "{kiemTra.chuyenKhoa.batBuoc}")
        Long idChuyenKhoa,

        @Size(max = 50, message = "{kiemTra.soGiayPhep.toiDa}")
        String soGiayPhep,

        @Size(max = 100, message = "{kiemTra.hocVi.toiDa}")
        String hocVi,

        @Size(max = 150, message = "{kiemTra.chucVu.toiDa}")
        String chucVu,

        @Min(value = 1950, message = "{kiemTra.namBatDauHanhNghe.toiThieu}")
        Integer namBatDauHanhNghe,

        @Size(max = 150, message = "{kiemTra.chucVuEn.toiDa}")
        String chucVuEn,

        @PastOrPresent(message = "{kiemTra.ngayCapGiayPhep.khongTuongLai}")
        LocalDate ngayCapGiayPhep,

        @Size(max = 200, message = "{kiemTra.noiCapGiayPhep.toiDa}")
        String noiCapGiayPhep,

        @Size(max = 200, message = "{kiemTra.noiCapGiayPhepEn.toiDa}")
        String noiCapGiayPhepEn,

        @Size(max = 500, message = "{kiemTra.phamViHanhNghe.toiDa}")
        String phamViHanhNghe,

        @Size(max = 500, message = "{kiemTra.phamViHanhNgheEn.toiDa}")
        String phamViHanhNgheEn,

        @Size(max = 300, message = "{kiemTra.gioiThieuNgan.toiDa}")
        String gioiThieuNgan,

        @Size(max = 300, message = "{kiemTra.gioiThieuNganEn.toiDa}")
        String gioiThieuNganEn,

        @Size(max = 5000, message = "{kiemTra.tieuSu.toiDa}")
        String tieuSu,

        @Size(max = 5000, message = "{kiemTra.tieuSuEn.toiDa}")
        String tieuSuEn,

        @Size(max = SO_NGON_NGU_TOI_DA, message = "{kiemTra.ngonNguKham.toiDa}")
        List<@NotBlank(message = MA_NGON_NGU_KHONG_HOP_LE) @Pattern(regexp = MA_NGON_NGU, message = MA_NGON_NGU_KHONG_HOP_LE) String> ngonNguKham,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.quaTrinhDaoTao.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> quaTrinhDaoTao,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.quaTrinhDaoTaoEn.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> quaTrinhDaoTaoEn,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.quaTrinhCongTac.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> quaTrinhCongTac,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.quaTrinhCongTacEn.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> quaTrinhCongTacEn,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.linhVucKhamChua.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> linhVucKhamChua,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.linhVucKhamChuaEn.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> linhVucKhamChuaEn,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.giaiThuong.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> giaiThuong,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.giaiThuongEn.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> giaiThuongEn,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.congTrinhNghienCuu.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> congTrinhNghienCuu,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.congTrinhNghienCuuEn.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> congTrinhNghienCuuEn,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.chungChi.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> chungChi,

        @Size(max = SO_Y_TOI_DA, message = "{kiemTra.chungChiEn.toiDa}")
        List<@NotBlank(message = MOI_Y_KHONG_TRONG) @Size(max = DO_DAI_Y, message = MOI_Y_TOI_DA) @Pattern(regexp = MOT_DONG, message = MOI_Y_MOT_DONG) String> chungChiEn) {

    /** Hồ sơ ban đầu của bác sĩ mới, để thêm và sửa dùng chung 1 cách gán ({@code BacSiMapper.capNhatHoSo}). */
    public CapNhatHoSoBacSiRequest hoSoBanDau() {
        return new CapNhatHoSoBacSiRequest(1, hocVi, chucVu, chucVuEn, namBatDauHanhNghe, ngayCapGiayPhep,
                noiCapGiayPhep, noiCapGiayPhepEn, phamViHanhNghe, phamViHanhNgheEn, gioiThieuNgan, gioiThieuNganEn,
                tieuSu, tieuSuEn, ngonNguKham, quaTrinhDaoTao, quaTrinhDaoTaoEn, quaTrinhCongTac, quaTrinhCongTacEn,
                linhVucKhamChua, linhVucKhamChuaEn, giaiThuong, giaiThuongEn, congTrinhNghienCuu,
                congTrinhNghienCuuEn, chungChi, chungChiEn);
    }
}
