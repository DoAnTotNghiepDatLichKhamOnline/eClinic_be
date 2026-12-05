
package iuh.fit.se.eclinic.notification.sms;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class ZunoySmsGateway {

    private final RestClient client;
    private final Environment env;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ZunoySmsGateway(Environment env) {
        this.env = env;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.client = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    /**
     * Gửi SMS vào Zunoy Sandbox.
     */
    public String gui(
            String phone,
            String content,
            String requestId
    ) {

        // 1. Đọc cấu hình từ .env thông qua Spring Environment
        String endpoint = env.getProperty("ZUNOY_ENDPOINT");
        String apiKey = env.getProperty("ZUNOY_API_KEY");
        String senderIdValue = env.getProperty("ZUNOY_SENDER_ID");

        // 2. Kiểm tra cấu hình
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalStateException(
                    "Thieu ZUNOY_ENDPOINT trong .env"
            );
        }

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Thieu ZUNOY_API_KEY trong .env"
            );
        }

        if (senderIdValue == null || senderIdValue.isBlank()) {
            throw new IllegalStateException(
                    "Thieu ZUNOY_SENDER_ID trong .env"
            );
        }

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException(
                    "Noi dung SMS rong"
            );
        }

        // 3. Chuyển Sender ID sang Integer
        int senderId;

        try {
            senderId = Integer.parseInt(senderIdValue.trim());

            if (senderId <= 0) {
                throw new NumberFormatException(
                        "Sender ID phai lon hon 0"
                );
            }

        } catch (NumberFormatException ex) {
            throw new IllegalStateException(
                    "ZUNOY_SENDER_ID phai la so nguyen hop le",
                    ex
            );
        }

        // 4. Định dạng nội dung SMS thành nhiều dòng
        String messageToSend = dinhDangNoiDung(content);

        // 5. Đọc tùy chọn hiển thị số điện thoại
        boolean includePhone = env.getProperty(
                "ZUNOY_INCLUDE_PHONE_IN_MESSAGE",
                Boolean.class,
                false
        );

        if (includePhone) {

            String recipientPhone =
                    chuanHoaSoDienThoai(phone);

            messageToSend +=
                    "\n\n[SĐT người nhận: "
                            + recipientPhone
                            + "]";
        }

        // 6. Tạo JSON theo đúng mẫu API Dashboard Zunoy
        Map<String, Object> body = new LinkedHashMap<>();

        body.put("message", messageToSend);
        body.put("senderId", senderId);

        try {

            // 7. Gửi request đến Zunoy
            ResponseEntity<String> response = client.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)

                    // Theo mẫu cURL: không thêm Bearer
                    .header("Authorization", apiKey)

                    .body(body)
                    .retrieve()
                    .toEntity(String.class);

            String responseBody = response.getBody();

            // 8. Kiểm tra lỗi nghiệp vụ từ response
            kiemTraResponseZunoy(
                    responseBody,
                    senderId,
                    apiKey,
                    requestId
            );

            return "HTTP_" + response.getStatusCode().value();

        } catch (RestClientResponseException ex) {

            String responseBody = anToan(
                    ex.getResponseBodyAsString(),
                    apiKey
            );

            String detail = responseBody.isBlank()
                    ? anToan(ex.getStatusText(), apiKey)
                    : responseBody;

            throw new IllegalStateException(
                    "Zunoy tu choi request"
                            + " | Request ID: " + requestId
                            + " | HTTP Status: "
                            + ex.getStatusCode().value()
                            + " | Response: " + detail,
                    ex
            );

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "Khong ket noi duoc Zunoy"
                            + " | Request ID: " + requestId
                            + " | Detail: "
                            + anToan(ex.getMessage(), apiKey),
                    ex
            );
        }
    }

    /**
     * Tự động xuống dòng trước các thông tin:
     * Thời gian, bác sĩ, phòng, mã tra cứu,
     * phiếu khám và tra cứu lịch hẹn.
     */
    private String dinhDangNoiDung(String content) {

        String formatted = content.trim();

        formatted = formatted.replaceAll(
                "\\s+(?=(?:Thoi gian|Thời gian"
                        + "|Bac si|Bác sĩ"
                        + "|Phong|Phòng"
                        + "|Ma tra cuu|Mã tra cứu"
                        + "|Phieu kham|Phiếu khám"
                        + "|Tra cuu|Tra cứu):)",
                "\n"
        );

        return formatted;
    }

    /**
     * Kiểm tra lỗi nghiệp vụ trong JSON response của Zunoy.
     */
    private void kiemTraResponseZunoy(
            String responseBody,
            int senderId,
            String apiKey,
            String requestId
    ) {

        if (responseBody == null || responseBody.isBlank()) {
            return;
        }

        JsonNode json;

        try {
            json = objectMapper.readTree(responseBody);
        } catch (JsonProcessingException ex) {
            return;
        }

        String message = json.path("msg").asText("");

        String normalizedMessage =
                message.toLowerCase(Locale.ROOT);

        if (normalizedMessage.contains(
                "invalid or inactive sender"
        )) {

            throw new IllegalStateException(
                    "Zunoy bao Sender ID khong hop le "
                            + "hoac chua duoc kich hoat"
                            + " | Sender ID: " + senderId
                            + " | Request ID: " + requestId
                            + " | Response: "
                            + anToan(responseBody, apiKey)
            );
        }

        if (normalizedMessage.contains("invalid slug")) {

            throw new IllegalStateException(
                    "Zunoy bao Invalid Slug"
                            + " | Request ID: " + requestId
                            + " | Response: "
                            + anToan(responseBody, apiKey)
            );
        }
    }

    /**
     * Chuẩn hóa số điện thoại Việt Nam.
     */
    private static String chuanHoaSoDienThoai(String phone) {

        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException(
                    "Thieu so dien thoai nhan SMS"
            );
        }

        String value = phone.replaceAll("[\\s().-]", "");

        if (value.startsWith("00")) {
            value = "+" + value.substring(2);

        } else if (value.startsWith("+")) {
            // Giữ nguyên số đã có mã quốc gia.

        } else if (value.startsWith("84")) {
            value = "+" + value;

        } else if (value.startsWith("0")) {
            value = "+84" + value.substring(1);

        } else if (value.matches("9\\d{8}")) {
            value = "+84" + value;

        } else {
            value = "+" + value;
        }

        return value;
    }

    /**
     * Che API Key trước khi ghi log.
     */
    private String anToan(String value, String apiKey) {

        if (value == null || value.isBlank()) {
            return "";
        }

        String safe = value.replaceAll(
                "[\\r\\n\\t]+",
                " "
        );

        if (apiKey != null && !apiKey.isBlank()) {
            safe = safe.replace(apiKey, "***");
        }

        return safe.trim();
    }
}
