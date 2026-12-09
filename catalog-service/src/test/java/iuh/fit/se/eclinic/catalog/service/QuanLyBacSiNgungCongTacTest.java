package iuh.fit.se.eclinic.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import iuh.fit.se.eclinic.catalog.client.LichLamViecClient;
import iuh.fit.se.eclinic.catalog.client.LichLamViecClient.KetQuaHuyCa;
import iuh.fit.se.eclinic.catalog.client.TaiKhoanClient;
import iuh.fit.se.eclinic.catalog.dto.response.KetQuaNgungCongTacResponse;
import iuh.fit.se.eclinic.catalog.mapper.BacSiMapper;
import iuh.fit.se.eclinic.catalog.repository.BacSiRepository;
import iuh.fit.se.eclinic.catalog.repository.ChuyenKhoaRepository;
import iuh.fit.se.eclinic.catalog.repository.LichHenChiDocRepository;
import iuh.fit.se.eclinic.catalog.repository.LichLamViecChiDocRepository;
import iuh.fit.se.eclinic.catalog.service.impl.QuanLyBacSiServiceImpl;
import iuh.fit.se.eclinic.common.entity.catalog.BacSi;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.TrangThaiBacSi;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import jakarta.persistence.EntityManager;

/** Ngừng công tác chạy tiếp bước còn lại khi một service không phản hồi (không cần Spring context). */
class QuanLyBacSiNgungCongTacTest {

    private static final long ID_BAC_SI = 7L;
    private static final long ID_TAI_KHOAN = 42L;
    private static final long ID_QUAN_TRI = 1L;

    private BacSiRepository bacSiRepository;
    private TaiKhoanClient taiKhoanClient;
    private LichLamViecClient lichLamViecClient;
    private BacSi bacSi;
    private QuanLyBacSiServiceImpl service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        bacSiRepository = mock(BacSiRepository.class);
        taiKhoanClient = mock(TaiKhoanClient.class);
        lichLamViecClient = mock(LichLamViecClient.class);
        HoSoBacSiService hoSoBacSiService = mock(HoSoBacSiService.class);
        TransactionTemplate giaoDich = mock(TransactionTemplate.class);
        when(giaoDich.execute(any())).thenAnswer(
                goi -> ((TransactionCallback<Object>) goi.getArgument(0)).doInTransaction(null));

        TaiKhoan taiKhoan = new TaiKhoan();
        ReflectionTestUtils.setField(taiKhoan, "id", ID_TAI_KHOAN);
        bacSi = new BacSi();
        bacSi.setTaiKhoan(taiKhoan);
        bacSi.setTrangThai(TrangThaiBacSi.DANG_CONG_TAC);
        when(bacSiRepository.findByIdForUpdate(ID_BAC_SI)).thenReturn(Optional.of(bacSi));
        when(hoSoBacSiService.layHoSo(ID_BAC_SI)).thenReturn(null);

        service = new QuanLyBacSiServiceImpl(bacSiRepository, mock(ChuyenKhoaRepository.class),
                mock(LichHenChiDocRepository.class), mock(LichLamViecChiDocRepository.class), taiKhoanClient,
                lichLamViecClient, hoSoBacSiService, mock(BacSiMapper.class), giaoDich, mock(EntityManager.class));
    }

    private LoiNghiepVu ngungCongTacLoi() {
        return catchThrowableOfType(LoiNghiepVu.class, () -> service.ngungCongTac(ID_QUAN_TRI, ID_BAC_SI, " Nghỉ "));
    }

    private void bookingKhongPhanHoi() {
        when(lichLamViecClient.huyCaSapToi(anyLong(), anyLong(), anyString()))
                .thenThrow(new LoiNghiepVu(MaLoi.DICH_VU_NOI_BO_LOI));
    }

    private void bookingHuyDuoc() {
        when(lichLamViecClient.huyCaSapToi(anyLong(), anyLong(), anyString())).thenReturn(new KetQuaHuyCa(2, 3));
    }

    private void identityKhongPhanHoi() {
        doThrow(new LoiNghiepVu(MaLoi.DICH_VU_NOI_BO_LOI)).when(taiKhoanClient)
                .voHieuHoa(anyLong(), anyString());
    }

    @Test
    void bookingKhongPhanHoi_vanKhoaTaiKhoan_baoChuaHuyCa() {
        bookingKhongPhanHoi();

        LoiNghiepVu loi = ngungCongTacLoi();

        assertThat(loi).isNotNull();
        assertThat(loi.getMaLoi()).isEqualTo(MaLoi.DICH_VU_NOI_BO_LOI);
        assertThat(loi.getKhoaThongDiep()).endsWith("ChuaHuyCa");
        verify(taiKhoanClient).voHieuHoa(ID_TAI_KHOAN, "Nghỉ");
        assertThat(bacSi.getTrangThai()).isEqualTo(TrangThaiBacSi.NGUNG_CONG_TAC);
    }

    @Test
    void identityKhongPhanHoi_baoChuaKhoaTaiKhoan() {
        bookingHuyDuoc();
        identityKhongPhanHoi();

        LoiNghiepVu loi = ngungCongTacLoi();

        assertThat(loi).isNotNull();
        assertThat(loi.getMaLoi()).isEqualTo(MaLoi.DICH_VU_NOI_BO_LOI);
        assertThat(loi.getKhoaThongDiep()).endsWith("ChuaKhoaTaiKhoan");
        verify(lichLamViecClient).huyCaSapToi(ID_BAC_SI, ID_QUAN_TRI, "Nghỉ");
    }

    @Test
    void caHaiKhongPhanHoi_baoChuaXong() {
        bookingKhongPhanHoi();
        identityKhongPhanHoi();

        LoiNghiepVu loi = ngungCongTacLoi();

        assertThat(loi).isNotNull();
        assertThat(loi.getMaLoi()).isEqualTo(MaLoi.DICH_VU_NOI_BO_LOI);
        assertThat(loi.getKhoaThongDiep()).endsWith("ChuaXong");
    }

    @Test
    void bookingBaoLoiNghiepVu_dungNgay() {
        LoiNghiepVu loiGoc = new LoiNghiepVu(MaLoi.KHONG_CO_QUYEN);
        when(lichLamViecClient.huyCaSapToi(anyLong(), anyLong(), anyString())).thenThrow(loiGoc);

        LoiNghiepVu loi = ngungCongTacLoi();

        assertThat(loi).isSameAs(loiGoc);
        verify(taiKhoanClient, never()).voHieuHoa(anyLong(), anyString());
    }

    @Test
    void caHaiThanhCong_traSoLieu() {
        bookingHuyDuoc();

        KetQuaNgungCongTacResponse ketQua = service.ngungCongTac(ID_QUAN_TRI, ID_BAC_SI, "Nghỉ");

        assertThat(ketQua.soCaDaHuy()).isEqualTo(2);
        assertThat(ketQua.soLichHenCanDoi()).isEqualTo(3);
        verify(taiKhoanClient).voHieuHoa(ID_TAI_KHOAN, "Nghỉ");
    }

}
