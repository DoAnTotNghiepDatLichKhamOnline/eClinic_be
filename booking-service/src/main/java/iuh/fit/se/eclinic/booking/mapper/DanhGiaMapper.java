package iuh.fit.se.eclinic.booking.mapper;

import org.springframework.stereotype.Component;

import iuh.fit.se.eclinic.booking.dto.response.DanhGiaCuaBacSiResponse;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaCuaToiResponse;
import iuh.fit.se.eclinic.booking.dto.response.CauHinhQuanTriResponse.QuanTriThucHien;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichSuDanhGiaResponse;
import iuh.fit.se.eclinic.booking.service.CauHinhService;
import iuh.fit.se.eclinic.common.entity.booking.DanhGia;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.booking.LichSuDanhGia;
import iuh.fit.se.eclinic.common.entity.identity.QuanTriVien;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DanhGiaMapper {

    /** Đánh giá từ mức sao này trở xuống có theo dõi xử lý. */
    public static final int SO_SAO_THEO_DOI = 2;

    private final CauHinhService cauHinhService;

    public DanhGiaCuaToiResponse toCuaToi(DanhGia danhGia) {
        return new DanhGiaCuaToiResponse(danhGia.getSoSao(), danhGia.getNhanXet(), danhGia.getNgayTao(),
                danhGia.getNgayTao().plusDays(cauHinhService.hienTai().soNgayDuocSuaDanhGia()));
    }

    /** Ẩn danh với bác sĩ: không đưa tên bệnh nhân, mã lịch hẹn. */
    public DanhGiaCuaBacSiResponse toCuaBacSi(DanhGia danhGia) {
        return new DanhGiaCuaBacSiResponse(danhGia.getSoSao(), danhGia.getNhanXet(),
                danhGia.getLichHen().getKhungGio().getGioBatDau().toLocalDate(), danhGia.getNgayTao());
    }

    /**
     * Tên chuyên khoa theo ngôn ngữ của request (Accept-Language). {@code theoDoi} null với đánh giá 3-5 sao; trạng thái
     * chưa ai cập nhật (NULL) trả về CHUA_XU_LY.
     */
    public DanhGiaQuanTriResponse toQuanTri(DanhGia danhGia) {
        LichHen lichHen = danhGia.getLichHen();
        return new DanhGiaQuanTriResponse(danhGia.getId(), danhGia.getSoSao(), danhGia.getNhanXet(),
                danhGia.getNgayTao(), danhGia.getNgayCapNhat(), lichHen.getMaTraCuu(),
                lichHen.getKhungGio().getGioBatDau().toLocalDate(), lichHen.getHoSoBenhNhan().getId(),
                lichHen.getHoSoBenhNhan().getHoTen(), danhGia.getBacSi().getId(),
                danhGia.getBacSi().getTaiKhoan().getHoTen(), danhGia.getBacSi().getChuyenKhoa().ten(NgonNgu.hienTai()),
                new DanhGiaQuanTriResponse.KiemDuyet(danhGia.isDaAn(), danhGia.getLyDoAn(), danhGia.getAnLuc(),
                        quanTri(danhGia.getQuanTriAn())),
                danhGia.getSoSao() > SO_SAO_THEO_DOI ? null
                        : new DanhGiaQuanTriResponse.TheoDoi(trangThaiTheoDoi(danhGia), danhGia.getGhiChuNoiBo(),
                                danhGia.getTheoDoiLuc(), quanTri(danhGia.getQuanTriTheoDoi())));
    }

    public LichSuDanhGiaResponse toLichSu(LichSuDanhGia dong) {
        return new LichSuDanhGiaResponse(dong.getId(), dong.getHanhDong(), dong.getLyDo(), dong.getGiaTriTruoc(),
                dong.getGiaTriSau(), dong.getNgayTao(), quanTri(dong.getQuanTri()));
    }

    /** Trạng thái theo dõi; NULL (chưa ai cập nhật) = CHUA_XU_LY. */
    public static TrangThaiTheoDoiDanhGia trangThaiTheoDoi(DanhGia danhGia) {
        return danhGia.getTrangThaiTheoDoi() == null ? TrangThaiTheoDoiDanhGia.CHUA_XU_LY
                : danhGia.getTrangThaiTheoDoi();
    }

    private static QuanTriThucHien quanTri(QuanTriVien quanTri) {
        return quanTri == null ? null : new QuanTriThucHien(quanTri.getId(), quanTri.getTaiKhoan().getHoTen());
    }
}
