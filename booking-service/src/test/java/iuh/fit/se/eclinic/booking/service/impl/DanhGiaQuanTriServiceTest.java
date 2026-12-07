package iuh.fit.se.eclinic.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import iuh.fit.se.eclinic.booking.dto.request.BoLocDanhGiaQuanTri;
import iuh.fit.se.eclinic.booking.dto.response.TongQuanDanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.mapper.DanhGiaMapper;
import iuh.fit.se.eclinic.booking.repository.DanhGiaRepository;
import iuh.fit.se.eclinic.booking.repository.DanhGiaRepository.SoDanhGiaTheoNhom;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.service.CauHinhService;
import iuh.fit.se.eclinic.booking.service.HoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.TaiKhoanService;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;

/** Bộ lọc và tổng quan đánh giá cho quản trị viên (không cần Spring context). */
class DanhGiaQuanTriServiceTest {

    private static final BoLocDanhGiaQuanTri KHONG_LOC = boLoc(null, null, null);

    private DanhGiaRepository danhGiaRepository;
    private DanhGiaServiceImpl service;

    @BeforeEach
    void setUp() {
        danhGiaRepository = mock(DanhGiaRepository.class);
        service = new DanhGiaServiceImpl(danhGiaRepository, mock(LichHenRepository.class),
                mock(HoSoBenhNhanService.class), mock(TaiKhoanService.class), mock(DanhGiaMapper.class),
                mock(CauHinhService.class));
        when(danhGiaRepository.timChoQuanTri(any(), any(), any(), any(), any(), any(), any(), anyBoolean(),
                anyCollection(), any(Pageable.class))).thenReturn(Page.empty());
    }

    @Test
    void soSaoRongLaMoiMucSaoConDanhSachThiGiuNguyen() {
        service.choQuanTri(KHONG_LOC, List.of(), 0, 20);
        verify(danhGiaRepository).timChoQuanTri(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(),
                eq(false), eq(List.of(1, 2, 3, 4, 5)), any(Pageable.class));

        service.choQuanTri(KHONG_LOC, List.of(1, 2), 0, 20);
        verify(danhGiaRepository).timChoQuanTri(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(),
                eq(false), eq(List.of(1, 2)), any(Pageable.class));
    }

    @Test
    void khoangNgayTinhCaHaiDauThanhNuaKhoangMo() {
        service.choQuanTri(new BoLocDanhGiaQuanTri(null, null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
                null, null, null), null, 0, 20);
        verify(danhGiaRepository).timChoQuanTri(isNull(), isNull(), eq(LocalDateTime.of(2026, 11, 1, 0, 0)),
                eq(LocalDateTime.of(2026, 12, 1, 0, 0)), isNull(), isNull(), isNull(), anyBoolean(), anyCollection(),
                any(Pageable.class));

        service.choQuanTri(new BoLocDanhGiaQuanTri(null, null, LocalDate.of(2026, 11, 1), null, null, null, null),
                null, 0, 20);
        verify(danhGiaRepository).timChoQuanTri(isNull(), isNull(), eq(LocalDateTime.of(2026, 11, 1, 0, 0)),
                isNull(), isNull(), isNull(), isNull(), anyBoolean(), anyCollection(), any(Pageable.class));
    }

    @Test
    void denNgayTruocTuNgayBiTuChoi() {
        LoiNghiepVu loi = catchThrowableOfType(LoiNghiepVu.class, () -> service.choQuanTri(
                new BoLocDanhGiaQuanTri(null, null, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 10), null, null,
                        null),
                null, 0, 20));
        assertThat(loi.getMaLoi()).isEqualTo(MaLoi.DU_LIEU_KHONG_HOP_LE);
        assertThat(loi.getKhoaThongDiep()).isEqualTo("loi.DU_LIEU_KHONG_HOP_LE.khoangNgay");
    }

    @Test
    void tuKhoaThanhMauLikeDaEscape() {
        ArgumentCaptor<String> mau = ArgumentCaptor.forClass(String.class);
        service.choQuanTri(boLoc(" 50% ", null, null), null, 0, 20);
        service.choQuanTri(boLoc("   ", null, null), null, 0, 20);
        verify(danhGiaRepository, times(2)).timChoQuanTri(any(), any(), any(), any(), mau.capture(), any(), any(),
                anyBoolean(), anyCollection(), any(Pageable.class));
        assertThat(mau.getAllValues()).containsExactly("%50!%%", null);
    }

    @Test
    void locHienThiVaTheoDoiDuocTruyenXuong() {
        service.choQuanTri(boLoc(null, true, TrangThaiTheoDoiDanhGia.CHUA_XU_LY), null, 0, 20);
        verify(danhGiaRepository).timChoQuanTri(isNull(), isNull(), isNull(), isNull(), isNull(), eq(true),
                eq(TrangThaiTheoDoiDanhGia.CHUA_XU_LY), eq(true), anyCollection(), any(Pageable.class));

        service.choQuanTri(boLoc(null, false, TrangThaiTheoDoiDanhGia.DA_XU_LY), null, 0, 20);
        verify(danhGiaRepository).timChoQuanTri(isNull(), isNull(), isNull(), isNull(), isNull(), eq(false),
                eq(TrangThaiTheoDoiDanhGia.DA_XU_LY), eq(false), anyCollection(), any(Pageable.class));

        service.tongQuanChoQuanTri(boLoc(null, null, TrangThaiTheoDoiDanhGia.CHUA_XU_LY));
        verify(danhGiaRepository).demTheoNhomChoQuanTri(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(),
                eq(TrangThaiTheoDoiDanhGia.CHUA_XU_LY), eq(true));
    }

    @Test
    void tongQuanTinhTrungBinhPhanBoVaSoDanhGiaThap() {
        when(danhGiaRepository.demTheoNhomChoQuanTri(any(), any(), any(), any(), any(), any(), any(), anyBoolean()))
                .thenReturn(List.of(nhom(1, false, null, 2), nhom(2, false, null, 1), nhom(5, false, null, 3)));
        TongQuanDanhGiaQuanTriResponse tongQuan = service.tongQuanChoQuanTri(KHONG_LOC);
        assertThat(tongQuan.diemTrungBinh()).isEqualTo(3.2);
        assertThat(tongQuan.soDanhGia()).isEqualTo(6);
        assertThat(tongQuan.phanBo()).containsExactly(entry(1, 2L), entry(2, 1L), entry(3, 0L), entry(4, 0L), entry(5, 3L));
        assertThat(tongQuan.soDanhGiaThap()).isEqualTo(3);
    }

    @Test
    void tongQuanDemDaAnVaChuaXuLyTheoNhom() {
        when(danhGiaRepository.demTheoNhomChoQuanTri(any(), any(), any(), any(), any(), any(), any(), anyBoolean()))
                .thenReturn(List.of(nhom(1, true, null, 1), nhom(2, false, TrangThaiTheoDoiDanhGia.DA_LIEN_HE, 2),
                        nhom(2, false, null, 1), nhom(4, false, null, 3)));
        TongQuanDanhGiaQuanTriResponse tongQuan = service.tongQuanChoQuanTri(KHONG_LOC);
        assertThat(tongQuan.soDaAn()).isEqualTo(1);
        assertThat(tongQuan.soChuaXuLy()).isEqualTo(2);
        assertThat(tongQuan.soDanhGia()).isEqualTo(7);
        assertThat(tongQuan.phanBo()).containsExactly(entry(1, 1L), entry(2, 3L), entry(3, 0L), entry(4, 3L), entry(5, 0L));
        // (1 + 6 + 12) / 7 = 2.71 -> 2.7
        assertThat(tongQuan.diemTrungBinh()).isEqualTo(2.7);
        assertThat(tongQuan.soDanhGiaThap()).isEqualTo(4);
    }

    @Test
    void tongQuanKhongCoDanhGia() {
        when(danhGiaRepository.demTheoNhomChoQuanTri(any(), any(), any(), any(), any(), any(), any(), anyBoolean()))
                .thenReturn(List.of());
        TongQuanDanhGiaQuanTriResponse tongQuan = service.tongQuanChoQuanTri(KHONG_LOC);
        assertThat(tongQuan.diemTrungBinh()).isNull();
        assertThat(tongQuan.soDanhGia()).isZero();
        assertThat(tongQuan.phanBo()).containsOnlyKeys(1, 2, 3, 4, 5).allSatisfy((sao, soLuong) ->
                assertThat(soLuong).isZero());
        assertThat(tongQuan.soDanhGiaThap()).isZero();
        assertThat(tongQuan.soDaAn()).isZero();
        assertThat(tongQuan.soChuaXuLy()).isZero();
    }

    private static BoLocDanhGiaQuanTri boLoc(String tuKhoa, Boolean daAn, TrangThaiTheoDoiDanhGia theoDoi) {
        return new BoLocDanhGiaQuanTri(null, null, null, null, tuKhoa, daAn, theoDoi);
    }

    private static SoDanhGiaTheoNhom nhom(int soSao, boolean daAn, TrangThaiTheoDoiDanhGia theoDoi, long soLuong) {
        return new SoDanhGiaTheoNhom() {
            @Override
            public int getSoSao() {
                return soSao;
            }

            @Override
            public boolean getDaAn() {
                return daAn;
            }

            @Override
            public TrangThaiTheoDoiDanhGia getTrangThaiTheoDoi() {
                return theoDoi;
            }

            @Override
            public long getSoLuong() {
                return soLuong;
            }
        };
    }
}
