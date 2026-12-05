package iuh.fit.se.eclinic.notification.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.sms")
public record SmsProperties(
        @DefaultValue("ZUNOY") Provider provider,
        @DefaultValue("true") boolean sandbox,
        @DefaultValue("https://rest.esms.vn/MainService.svc/json/SendMultipleMessage_V4_post_json/") String endpoint,
        @DefaultValue("") String apiKey,
        @DefaultValue("") String secretKey,
        @DefaultValue("Baotrixemay") String brandname,
        @DefaultValue("2") String smsType,
        @DefaultValue("0") String isUnicode,
        @DefaultValue("https://sms.sandbox.zunoy.com/v1/send") String zunoyEndpoint,
        @DefaultValue("") String zunoyApiKey,
        @DefaultValue("eClinic") String zunoySender,
        @DefaultValue("5s") Duration chuKyGui,
        @DefaultValue({"1m", "5m", "30m", "2h"}) List<Duration> cacLanCho,
        @DefaultValue("20") int kichThuocLo,
        @DefaultValue("30") int soNgayGiu) {
    public enum Provider { ESMS, ZUNOY }
}
