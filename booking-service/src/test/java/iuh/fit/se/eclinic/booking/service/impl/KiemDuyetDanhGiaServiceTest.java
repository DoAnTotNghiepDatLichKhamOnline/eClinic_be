package iuh.fit.se.eclinic.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import iuh.fit.se.eclinic.booking.dto.request.TheoDoiDanhGiaRequest;
import iuh.fit.se.eclinic.booking.mapper.DanhGiaMapper;
import iuh.fit.se.eclinic.booking.repository.DanhGiaRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.LichSuDanhGiaRepository;
import iuh.fit.se.eclinic.booking.repository.QuanTriVienChiDocRepository;
import iuh.fit.se.eclinic.common.entity.booking.DanhGia;
import iuh.fit.se.eclinic.common.entity.booking.LichSuDanhGia;
import iuh.fit.se.eclinic.common.entity.identity.QuanTriVien;
import iuh.fit.se.eclinic.common.enums.HanhDongDanhGia;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;

/** Ẩn / hiện lại và theo dõi xử lý đánh giá (không cần Spring context). */
class KiemDuyetDanhGiaServiceTest {

    private static final Long ID_TAI_KHOAN = 7L;
    private static final Long ID_QUAN_TRI = 3L;
    private static final Long ID = 100L;

    private DanhGiaRepository danhGiaRepository;
    private LichSuDanhGiaRepository lichSuDanhGiaRepository;
    private QuanTriVien quanTri;
    private KiemDuyetDanhGiaServiceImpl service;

    @BeforeEach
    void setUp() {
        danhGiaRepository = mock(DanhGiaRepository.class);
        lichSuDanhGiaRepository = mock(LichSuDanhGiaRepository.class);
        QuanTriVienChiDocRepository quanTriVienChiDocRepository = mock(QuanTriVienChiDocRepository.class);
        quanTri = mock(QuanTriVien.class);
        when(quanTri.getId()).thenReturn(ID_QUAN_TRI);
        when(quanTriVienChiDocRepository.findByTaiKhoanId(ID_TAI_KHOAN)).thenReturn(Optional.of(quanTri));
        service = new KiemDuyetDanhGiaServiceImpl(danhGiaRepository, lichSuDanhGiaRepository,
                mock(LichHenRepository.class), quanTriVienChiDocRepository, mock(DanhGiaMapper.class));
    }

    @Test
    void anGhiLichSuVoiLyDoDaCatKhoangTrang() {
        coDanhGia(1, null, null);
        when(danhGiaRepository.an(eq(ID), anyString(), anyLong(), any())).thenReturn(1);

        service.an(ID_TAI_KHOAN, ID, "  Lộ số điện thoại  ");

        verify(danhGiaRepository).an(eq(ID), eq("Lộ số điện thoại"), eq(ID_QUAN_TRI), any());
        LichSuDanhGia dong = lichSuDaLuu();
        assertThat(dong.getHanhDong()).isEqualTo(HanhDongDanhGia.AN);
        assertThat(dong.getLyDo()).isEqualTo("Lộ số điện thoại");
        assertThat(dong.getQuanTri()).isSameAs(quanTri);
    }

    @Test
    void anKhiDaBiAnHoacKhongCoDanhGiaThiBaoLoiVaKhongGhiLichSu() {
        coDanhGia(1, null, null);
        when(danhGiaRepository.an(eq(ID), anyString(), anyLong(), any())).thenReturn(0);
        LoiNghiepVu loi = catchThrowableOfType(LoiNghiepVu.class, () -> service.an(ID_TAI_KHOAN, ID, "spam"));
        assertThat(loi.getMaLoi()).isEqualTo(MaLoi.DU_LIEU_DA_THAY_DOI);
        assertThat(loi.getKhoaThongDiep()).isEqualTo("loi.DU_LIEU_DA_THAY_DOI.danhGiaDaAn");

        when(danhGiaRepository.findByLichHenId(ID)).thenReturn(Optional.empty());
        loi = catchThrowableOfType(LoiNghiepVu.class, () -> service.an(ID_TAI_KHOAN, ID, "spam"));
        assertThat(loi.getMaLoi()).isEqualTo(MaLoi.KHONG_TIM_THAY);
        verify(lichSuDanhGiaRepository, never()).save(any());
    }

    @Test
    void hienLaiKhiDangHienThiThiBaoLoi() {
        coDanhGia(2, null, null);
        when(danhGiaRepository.hienLai(ID)).thenReturn(0);
        LoiNghiepVu loi = catchThrowableOfType(LoiNghiepVu.class, () -> service.hienLai(ID_TAI_KHOAN, ID, "ok"));
        assertThat(loi.getMaLoi()).isEqualTo(MaLoi.DU_LIEU_DA_THAY_DOI);
        assertThat(loi.getKhoaThongDiep()).isEqualTo("loi.DU_LIEU_DA_THAY_DOI.danhGiaDaHien");
        verify(lichSuDanhGiaRepository, never()).save(any());
    }

    @Test
    void theoDoiDanhGiaBonSaoBiTuChoi() {
        coDanhGia(4, null, null);
        LoiNghiepVu loi = catchThrowableOfType(LoiNghiepVu.class, () -> service.capNhatTheoDoi(ID_TAI_KHOAN, ID,
                new TheoDoiDanhGiaRequest(TrangThaiTheoDoiDanhGia.DA_LIEN_HE, null)));
        assertThat(loi.getMaLoi()).isEqualTo(MaLoi.DU_LIEU_KHONG_HOP_LE);
        assertThat(loi.getKhoaThongDiep()).isEqualTo("loi.DU_LIEU_KHONG_HOP_LE.theoDoiDanhGia");
        verify(danhGiaRepository, never()).capNhatTheoDoi(any(), any(), any(), any(), any());
    }

    @Test
    void theoDoiKhongDoiGiThiKhongGhi() {
        coDanhGia(1, null, "gọi lại");
        service.capNhatTheoDoi(ID_TAI_KHOAN, ID, new TheoDoiDanhGiaRequest(TrangThaiTheoDoiDanhGia.CHUA_XU_LY,
                " gọi lại "));
        verify(danhGiaRepository, never()).capNhatTheoDoi(any(), any(), any(), any(), any());
        verify(lichSuDanhGiaRepository, never()).save(any());
    }

    @Test
    void theoDoiGhiTrangThaiTruocSauVaGhiChuDaCat() {
        coDanhGia(2, null, null);
        when(danhGiaRepository.capNhatTheoDoi(eq(ID), any(), any(), any(), any())).thenReturn(1);

        service.capNhatTheoDoi(ID_TAI_KHOAN, ID, new TheoDoiDanhGiaRequest(TrangThaiTheoDoiDanhGia.DA_LIEN_HE,
                "  gọi lại  "));

        verify(danhGiaRepository).capNhatTheoDoi(eq(ID), eq("DA_LIEN_HE"), eq("gọi lại"), eq(ID_QUAN_TRI), any());
        LichSuDanhGia dong = lichSuDaLuu();
        assertThat(dong.getHanhDong()).isEqualTo(HanhDongDanhGia.THEO_DOI);
        assertThat(dong.getGiaTriTruoc()).isEqualTo("CHUA_XU_LY");
        assertThat(dong.getGiaTriSau()).isEqualTo("DA_LIEN_HE");
        assertThat(dong.getLyDo()).isEqualTo("gọi lại");
    }

    @Test
    void theoDoiGhiChuRongThanhNull() {
        coDanhGia(2, TrangThaiTheoDoiDanhGia.DA_LIEN_HE, "gọi lại");
        when(danhGiaRepository.capNhatTheoDoi(eq(ID), any(), any(), any(), any())).thenReturn(1);

        service.capNhatTheoDoi(ID_TAI_KHOAN, ID, new TheoDoiDanhGiaRequest(TrangThaiTheoDoiDanhGia.DA_LIEN_HE, "   "));

        verify(danhGiaRepository).capNhatTheoDoi(eq(ID), eq("DA_LIEN_HE"), isNull(), eq(ID_QUAN_TRI), any());
        assertThat(lichSuDaLuu().getLyDo()).isNull();
    }

    private void coDanhGia(int soSao, TrangThaiTheoDoiDanhGia trangThai, String ghiChu) {
        DanhGia danhGia = mock(DanhGia.class);
        when(danhGia.getId()).thenReturn(ID);
        when(danhGia.getSoSao()).thenReturn(soSao);
        when(danhGia.getTrangThaiTheoDoi()).thenReturn(trangThai);
        when(danhGia.getGhiChuNoiBo()).thenReturn(ghiChu);
        when(danhGiaRepository.findByLichHenId(ID)).thenReturn(Optional.of(danhGia));
    }

    private LichSuDanhGia lichSuDaLuu() {
        ArgumentCaptor<LichSuDanhGia> dong = ArgumentCaptor.forClass(LichSuDanhGia.class);
        verify(lichSuDanhGiaRepository).save(dong.capture());
        return dong.getValue();
    }
}
