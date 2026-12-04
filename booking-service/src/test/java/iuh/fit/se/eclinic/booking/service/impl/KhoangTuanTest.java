package iuh.fit.se.eclinic.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import iuh.fit.se.eclinic.booking.service.impl.DatLichServiceImpl.KhoangTuan;

/** Khoảng tuần (thứ Hai–Chủ nhật) dùng để đếm giới hạn số lịch. 2026-12-07 là thứ Hai. */
class KhoangTuanTest {

    private static final LocalDateTime TUAN_TRUOC = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Test
    void giuaTuan_bayGioOTuanTruoc_caTuanTinhTuThuHai() {
        KhoangTuan tuan = KhoangTuan.cua(LocalDateTime.of(2026, 12, 9, 9, 0), TUAN_TRUOC);

        assertThat(tuan.tu()).isEqualTo(LocalDateTime.of(2026, 12, 7, 0, 0));
        assertThat(tuan.den()).isEqualTo(LocalDateTime.of(2026, 12, 14, 0, 0));
    }

    @Test
    void chuNhat_thuocTuanBatDauThuHaiTruocDo() {
        KhoangTuan tuan = KhoangTuan.cua(LocalDateTime.of(2026, 12, 13, 16, 0), TUAN_TRUOC);

        assertThat(tuan.tu()).isEqualTo(LocalDateTime.of(2026, 12, 7, 0, 0));
        assertThat(tuan.den()).isEqualTo(LocalDateTime.of(2026, 12, 14, 0, 0));
    }

    @Test
    void thuHai_batDauTuanMoi() {
        KhoangTuan tuan = KhoangTuan.cua(LocalDateTime.of(2026, 12, 14, 8, 0), TUAN_TRUOC);

        assertThat(tuan.tu()).isEqualTo(LocalDateTime.of(2026, 12, 14, 0, 0));
        assertThat(tuan.den()).isEqualTo(LocalDateTime.of(2026, 12, 21, 0, 0));
    }

    @Test
    void tuanDaBatDau_tuLaBayGio() {
        LocalDateTime bayGio = LocalDateTime.of(2026, 12, 10, 10, 0);

        KhoangTuan tuan = KhoangTuan.cua(LocalDateTime.of(2026, 12, 12, 9, 0), bayGio);

        assertThat(tuan.tu()).isEqualTo(bayGio);
        assertThat(tuan.den()).isEqualTo(LocalDateTime.of(2026, 12, 14, 0, 0));
    }
}
