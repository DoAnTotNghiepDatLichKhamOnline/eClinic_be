package iuh.fit.se.eclinic.booking.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Giới hạn khách nhập sai mã tra cứu / 4 số cuối SĐT khi mở phiếu khám, prefix {@code app.tra-cuu-phieu-kham}. */
@ConfigurationProperties("app.tra-cuu-phieu-kham")
public record TraCuuPhieuKhamProperties(
        @DefaultValue("5") int soLanSaiToiDaMoiMa,
        @DefaultValue("20") int soLanSaiToiDaMoiIp,
        @DefaultValue("15m") Duration cuaSo) {
}
