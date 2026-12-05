package iuh.fit.se.eclinic.notification.sms;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import tools.jackson.databind.JsonNode;
import iuh.fit.se.eclinic.notification.config.SmsProperties;
import lombok.extern.slf4j.Slf4j;

/** Adapter gọi eSMS SMS CSKH. Sandbox=1 không gửi tới điện thoại và không tính phí. */
@Slf4j @Component
public class ESmsGateway {
    private final RestClient client;
    private final SmsProperties properties;
    public ESmsGateway(SmsProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(java.time.Duration.ofSeconds(5));
        factory.setReadTimeout(java.time.Duration.ofSeconds(5));
        // Tự khởi tạo RestClient để không phụ thuộc vào bean RestClient.Builder
        // do Spring Boot cung cấp (bean này hiện không có trong ApplicationContext).
        this.client = RestClient.builder().requestFactory(factory).build();
    }
    public String gui(String phone, String content, String requestId) {
        if (properties.apiKey().isBlank() || properties.secretKey().isBlank())
            throw new IllegalStateException("Thieu ESMS_API_KEY hoac ESMS_SECRET_KEY");
        Map<String, String> body = new LinkedHashMap<>();
        body.put("ApiKey", properties.apiKey());
        body.put("SecretKey", properties.secretKey());
        body.put("Phone", phone);
        body.put("Content", content);
        body.put("Brandname", properties.brandname());
        body.put("SmsType", properties.smsType());
        body.put("IsUnicode", properties.isUnicode());
        body.put("Sandbox", properties.sandbox() ? "1" : "0");
        body.put("RequestId", requestId.length() > 50 ? requestId.substring(0, 50) : requestId);
        try {
            JsonNode response = client.post().uri(properties.endpoint()).contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(JsonNode.class);
            String code = response == null || response.get("CodeResult") == null ? "" : response.get("CodeResult").asText();
            if (!"100".equals(code)) {
                String safeCode = code.isBlank() ? "UNKNOWN" : code;
                String providerMessage = response != null && response.hasNonNull("ErrorMessage")
                        ? response.get("ErrorMessage").asText()
                        : "";
                providerMessage = lamSachThongDiep(providerMessage);
                throw new IllegalStateException("eSMS tu choi request, CodeResult=" + safeCode
                        + (providerMessage.isBlank() ? "" : ", ErrorMessage=" + providerMessage));
            }
            return response.hasNonNull("SMSID") ? response.get("SMSID").asText() : "ACCEPTED";
        } catch (RestClientException ex) {
            String detail = lamSachThongDiep(ex.getMessage());
            throw new IllegalStateException("Khong ket noi duoc eSMS (" + ex.getClass().getSimpleName() + ")"
                    + (detail.isBlank() ? "" : ": " + detail), ex);
        }
    }

    /** Không ghi newline hoặc giá trị credential nếu thông điệp lỗi có chứa chúng. */
    private static String lamSachThongDiep(String message) {
        if (message == null || message.isBlank()) return "";
        return message.replaceAll("[\\r\\n\\t]+", " ")
                .replaceAll("(?i)(ApiKey|SecretKey)\\s*([:=])\\s*[^,;\\s]+", "$1$2***")
                .trim();
    }
}
