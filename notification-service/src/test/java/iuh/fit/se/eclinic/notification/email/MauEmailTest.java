package iuh.fit.se.eclinic.notification.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.thongbao.SoanThongBao;
import iuh.fit.se.eclinic.common.thongbao.ThamSoThongBao;

/** Khối chi tiết lịch hẹn của email: dòng SĐT đặt lịch có khi đủ tham số mới, email cũ vẫn soạn được. */
class MauEmailTest {

    private static final String LIEN_KET = "http://fe.test/phieu-kham/token-abc";
    private static final String LIEN_KET_TRA_CUU = "http://fe.test/my-appointments";
    private static final String LIEN_KET_SO_KHAM = "http://fe.test/so-kham/SK-1";

    private final MauEmail mauEmail = taoMauEmail();

    private static MauEmail taoMauEmail() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasenames("thong-diep/chung", "thong-diep/identity", "thong-diep/notification");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        return new MauEmail(new SoanThongBao(messageSource), messageSource);
    }

    /** 7 tham số gốc như booking-service ghi trước khi có SĐT. */
    private static ThamSoThongBao thamSoGoc() {
        return ThamSoThongBao.tao().chu("Nguyễn Văn A").gioNgay(LocalDateTime.of(2026, 12, 18, 8, 30))
                .chu("Trần Thị B").haiNgonNgu("Phòng 101", "Room 101").haiNgonNgu("Tầng 1", "Floor 1")
                .chu("ECL-20261218-0001").chu(LIEN_KET);
    }

    @Test
    void duThamSoMoi_coDongSoDienThoaiSauMaTraCuuVaGoiYTraCuu() {
        String json = thamSoGoc().chu("0912345678").chu(LIEN_KET_TRA_CUU).toJson();

        MauEmail.Thu thu = mauEmail.soan("email.datLich", json, NgonNgu.VI);

        String html = thu.html();
        assertThat(html).contains("<li>Số điện thoại đặt lịch: <b>0912 345 678</b></li>")
                .contains("<a href=\"" + LIEN_KET_TRA_CUU + "\">" + LIEN_KET_TRA_CUU + "</a>")
                .contains("4 số cuối số điện thoại này");
        assertThat(html.indexOf("ECL-20261218-0001")).isLessThan(html.indexOf("Số điện thoại đặt lịch"));
        assertThat(html.indexOf("Số điện thoại đặt lịch")).isLessThan(html.indexOf(LIEN_KET_TRA_CUU));
        assertThat(html.indexOf(LIEN_KET_TRA_CUU)).isLessThan(html.indexOf(LIEN_KET));
        assertThat(thu.tieuDe()).contains("ECL-20261218-0001");
    }

    @Test
    void duThamSoMoi_tiengAnh() {
        String json = thamSoGoc().chu("0912345678").chu(LIEN_KET_TRA_CUU).toJson();

        String html = mauEmail.soan("email.nhacLich", json, NgonNgu.EN).html();

        assertThat(html).contains("<li>Booking phone: <b>0912 345 678</b></li>")
                .contains("last 4 digits of this phone at <a href=\"" + LIEN_KET_TRA_CUU + "\">");
    }

    @Test
    void thamSoCu_khongCoDongSoDienThoaiVaKhongLoi() {
        String json = thamSoGoc().toJson();

        String html = mauEmail.soan("email.doiLich", json, NgonNgu.VI).html();

        assertThat(html).contains("Mã tra cứu: <b>ECL-20261218-0001</b>").contains(LIEN_KET)
                .doesNotContain("Số điện thoại đặt lịch").doesNotContain("my-appointments");
    }

    @Test
    void capLai_duThamSoMoi_coSoKhamVaSoDienThoai() {
        String json = thamSoGoc().chu(LIEN_KET_SO_KHAM).chu("0987654321").chu(LIEN_KET_TRA_CUU).toJson();

        MauEmail.Thu thu = mauEmail.soan("email.capLaiLienKet", json, NgonNgu.VI);

        assertThat(thu.html()).contains("Số điện thoại đặt lịch: <b>0987 654 321</b>").contains(LIEN_KET_SO_KHAM)
                .contains(LIEN_KET_TRA_CUU);
        assertThat(thu.lienKet()).isEqualTo(LIEN_KET + " " + LIEN_KET_SO_KHAM);
    }

    @Test
    void capLai_thamSoCu_khongCoDongSoDienThoaiVaKhongLoi() {
        String json = thamSoGoc().chu(LIEN_KET_SO_KHAM).toJson();

        String html = mauEmail.soan("email.capLaiLienKet", json, NgonNgu.EN).html();

        assertThat(html).contains(LIEN_KET_SO_KHAM).doesNotContain("Booking phone")
                .doesNotContain("my-appointments");
    }

    @Test
    void soDienThoaiDuocEscapeVaDangKhacGiuNguyen() {
        String json = thamSoGoc().chu(" <b>&0912 ").chu(LIEN_KET_TRA_CUU).toJson();

        String html = mauEmail.soan("email.datLich", json, NgonNgu.VI).html();

        assertThat(html).contains("Số điện thoại đặt lịch: <b>&lt;b&gt;&amp;0912</b>").doesNotContain("<b>&0912");
    }

    @Test
    void soDienThoaiRong_boQuaDongSoDienThoai() {
        String json = thamSoGoc().chu("").chu(LIEN_KET_TRA_CUU).toJson();

        String html = mauEmail.soan("email.datLich", json, NgonNgu.VI).html();

        assertThat(html).doesNotContain("Số điện thoại đặt lịch").doesNotContain("my-appointments");
    }

    @Test
    void coEmail_coDongEmailSauSoDienThoai() {
        String json = thamSoGoc().chu("0912345678").chu(LIEN_KET_TRA_CUU).chu("an@example.com").toJson();

        String html = mauEmail.soan("email.datLich", json, NgonNgu.VI).html();

        assertThat(html).contains("<li>Email nhận thông báo: <b>an@example.com</b></li>");
        assertThat(html.indexOf("Số điện thoại đặt lịch")).isLessThan(html.indexOf("Email nhận thông báo"));
        assertThat(html.indexOf("Email nhận thông báo")).isLessThan(html.indexOf(LIEN_KET_TRA_CUU));
    }

    @Test
    void capLai_coEmail_tiengAnh() {
        String json = thamSoGoc().chu(LIEN_KET_SO_KHAM).chu("0987654321").chu(LIEN_KET_TRA_CUU)
                .chu("an@example.com").toJson();

        String html = mauEmail.soan("email.capLaiLienKet", json, NgonNgu.EN).html();

        assertThat(html).contains("Booking phone: <b>0987 654 321</b>")
                .contains("Notification email: <b>an@example.com</b>").contains(LIEN_KET_SO_KHAM);
    }

    @Test
    void emailRong_boQuaDongEmail() {
        String json = thamSoGoc().chu("0912345678").chu(LIEN_KET_TRA_CUU).chu("").toJson();

        String html = mauEmail.soan("email.benhNhanHuy", json, NgonNgu.VI).html();

        assertThat(html).contains("Số điện thoại đặt lịch").doesNotContain("Email nhận thông báo");
    }

    @Test
    void soThamSoKhac_vanBaoLoi() {
        String tamThamSo = thamSoGoc().chu("0912345678").toJson();
        String muoiMotThamSo = thamSoGoc().chu("0912345678").chu(LIEN_KET_TRA_CUU).chu("a@b.c").chu("x").toJson();

        assertThatThrownBy(() -> mauEmail.soan("email.datLich", tamThamSo, NgonNgu.VI))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> mauEmail.soan("email.datLich", muoiMotThamSo, NgonNgu.VI))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> mauEmail.soan("email.capLaiLienKet", thamSoGoc().toJson(), NgonNgu.VI))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dinhDangSoDienThoai() {
        assertThat(MauEmail.dinhDangSoDienThoai("0912345678")).isEqualTo("0912 345 678");
        assertThat(MauEmail.dinhDangSoDienThoai("+84912345678")).isEqualTo("+84912345678");
        assertThat(MauEmail.dinhDangSoDienThoai("091234567")).isEqualTo("091234567");
    }
}
