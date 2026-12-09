package iuh.fit.se.eclinic.chatbot.client;

import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.KhongTraCuuDuoc;
import iuh.fit.se.eclinic.chatbot.config.ChatbotProperties;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Đọc lịch hẹn, lượt khám, thông tin đặt lịch và đặt lịch cho chính người đang chat qua API "của tôi", gửi kèm JWT của
 * người đó. Ngày giờ trong các record là chuỗi ISO, nên không phụ thuộc cấu hình java.time của Jackson.
 */
@Slf4j
@Component
public class DuLieuCuaToiClient {

    private static final int SO_DONG_TOI_DA = 10;
    private static final int SO_DONG_LICH_SU = 100;
    /** Đặt lịch khoá dòng và gửi thông báo: chờ lâu hơn các lần đọc. */
    private static final Duration CHO_DAT_LICH = Duration.ofSeconds(8);
    private static final String X_FORWARDED_FOR = "X-Forwarded-For";

    private static final ParameterizedTypeReference<PhanHoiApi<TrangDuLieu<LichHenCuaToi>>> KIEU_LICH_HEN =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<PhanHoiApi<TrangDuLieu<LanKham>>> KIEU_LAN_KHAM =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<PhanHoiApi<List<LichHenCuaToi>>> KIEU_DANH_SACH_LICH_HEN =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<PhanHoiApi<ChiTietLichHen>> KIEU_CHI_TIET_LICH_HEN =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<PhanHoiApi<ThongTinDatLich>> KIEU_THONG_TIN_DAT_LICH =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<PhanHoiApi<DatLichDaDat>> KIEU_DAT_LICH =
            new ParameterizedTypeReference<>() {
            };

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LichHenCuaToi(String maPhieuKham, String maTraCuu, String linkPhieuKham, String trangThai, String ngay,
            String gioBatDauKhung, String gioKetThucKhung, BacSi bacSi, String tenChuyenKhoa, PhongKham phongKham,
            String hoTenBenhNhan, boolean laBanThan, boolean canDoiLich, String hoTenNguoiGiamHo, String lyDoKham) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BacSi(Long id, String hoTen, String hocVi) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PhongKham(String tenPhong, String tang) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LanKham(LichHenCuaToi lichHen, KetQua ketQua) {
    }

    /** Của kết quả khám chỉ lấy ngày tái khám đề xuất. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record KetQua(String ngayTaiKhamDeXuat) {
    }

    /** Phần cần để đặt lịch cho bản thân trong {@code thong-tin-dat-lich/cua-toi}; {@code banThan} null = chưa có hồ sơ. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ThongTinDatLich(BanThan banThan, String emailTaiKhoan, boolean banThanCoBaoHiemYTeGanNhat,
            List<NguoiThan> nguoiThan, List<Long> nguoiThanCoBaoHiemYTeGanNhat) {
    }

    /** 1 người thân tài khoản đã lưu ({@code NguoiThanDaLuuResponse}); {@code gioiTinh} là tên enum. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NguoiThan(Long id, String hoTen, String ngaySinh, String gioiTinh, String soDienThoai, String email,
            String diaChi, NguoiGiamHoLuu nguoiGiamHo) {
    }

    /** Người giám hộ đã lưu cùng người thân; {@code quanHe} là tên enum. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NguoiGiamHoLuu(String hoTen, String quanHe, String soDienThoai, String ngaySinh) {
    }

    /** Chi tiết 1 lịch hẹn của tôi ({@code LichHenChiTietCuaToiResponse}), bỏ phần đánh giá. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChiTietLichHen(LichHenCuaToi lichHen, String ngaySinhBenhNhan, String gioiTinhBenhNhan,
            String soDienThoaiLienHe, String emailLienHe, KetQua ketQua) {
    }

    /** Hồ sơ bệnh nhân của tài khoản; {@code gioiTinh} là tên enum. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BanThan(String trangThaiLienKet, String hoTen, String ngaySinh, String gioiTinh, String soDienThoai,
            String diaChi) {
    }

    /** Giống {@code DatLichRequest} của booking-service; {@code gioBatDauKhung} dạng {@code yyyy-MM-ddTHH:mm:ss}. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DatLichBody(Long idLichLamViec, Long idChuyenKhoa, String gioBatDauKhung, BenhNhanDat benhNhan,
            NguoiGiamHoDat nguoiGiamHo, String lyDoKham, Boolean datChoBanThan, Boolean luuNguoiThan) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BenhNhanDat(String hoTen, String ngaySinh, String gioiTinh, String soDienThoai, String email,
            Boolean coBaoHiemYTe, String diaChi) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record NguoiGiamHoDat(String hoTen, String quanHe, String soDienThoai, String ngaySinh) {
    }

    /** Giống {@code DatLichResponse} của booking-service, bỏ những gì chatbot không dùng. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DatLichDaDat(String maPhieuKham, String maTraCuu, String linkPhieuKham, Integer soThuTu, String ngay,
            String gioKhamDuKien, String gioBatDauKhung, String gioKetThucKhung, String trangThai, BacSi bacSi,
            PhongKham phongKham, String hoTenBenhNhan, boolean bacSiDoPhongKhamXep) {
    }

    /** booking-service từ chối đặt lịch (4xx): mã lỗi và câu thông báo theo ngôn ngữ của request. */
    public static class DatLichBiTuChoi extends RuntimeException {

        private static final long serialVersionUID = 1L;

        private final String maLoi;
        private final String thongDiep;

        public DatLichBiTuChoi(String maLoi, String thongDiep) {
            super(maLoi);
            this.maLoi = maLoi;
            this.thongDiep = thongDiep;
        }

        public String maLoi() {
            return maLoi;
        }

        public String thongDiep() {
            return thongDiep;
        }
    }

    /** Hết thời gian chờ khi đặt lịch: lịch có thể đã được đặt hoặc chưa, không được gửi lại. */
    public static class KhongRoKetQuaDatLich extends RuntimeException {

        private static final long serialVersionUID = 1L;
    }

    private final RestClient booking;
    private final RestClient bookingDatLich;
    private final JsonMapper jsonMapper;

    public DuLieuCuaToiClient(ChatbotProperties properties, JsonMapper jsonMapper) {
        this.booking = DuLieuPhongKhamClient.taoRestClient(properties.bookingUrl());
        this.bookingDatLich = DuLieuPhongKhamClient.taoRestClient(properties.bookingUrl(), CHO_DAT_LICH);
        this.jsonMapper = jsonMapper;
    }

    /** Tối đa 10 lịch hẹn còn phải khám của người cầm {@code token}, gần nhất trước. */
    public List<LichHenCuaToi> lichHenSapToi(String token) {
        return DuLieuPhongKhamClient.duLieu(DuLieuPhongKhamClient.goi("booking-service", () -> booking.get()
                .uri("/api/booking/lich-hen/cua-toi?loc=SAP_TOI&kichThuoc={n}", SO_DONG_TOI_DA)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(KIEU_LICH_HEN))).noiDung();
    }

    /** Tối đa 10 lượt đã khám mà người cầm {@code token} được xem kết quả, mới nhất trước. */
    public List<LanKham> lanKham(String token) {
        return DuLieuPhongKhamClient.duLieu(DuLieuPhongKhamClient.goi("booking-service", () -> booking.get()
                .uri("/api/booking/lich-su-kham/cua-toi?kichThuoc={n}", SO_DONG_TOI_DA)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(KIEU_LAN_KHAM))).noiDung();
    }

    /** Mọi lịch hẹn (mọi trạng thái, cho bản thân và người khác) của người cầm {@code token} có ngày khám trong khoảng. */
    public List<LichHenCuaToi> lichHenTrongKhoang(String token, LocalDate tu, LocalDate den) {
        return DuLieuPhongKhamClient.duLieu(DuLieuPhongKhamClient.goi("booking-service", () -> booking.get()
                .uri("/api/booking/lich-hen/cua-toi/lich?tuNgay={tu}&denNgay={den}", tu.toString(), den.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(KIEU_DANH_SACH_LICH_HEN)));
    }

    /** Trang đầu (tối đa 100) lịch hẹn đã qua của người cầm {@code token}: đã khám, đã hủy, không đến... */
    public List<LichHenCuaToi> lichSuLichHen(String token) {
        return DuLieuPhongKhamClient.duLieu(DuLieuPhongKhamClient.goi("booking-service", () -> booking.get()
                .uri("/api/booking/lich-hen/cua-toi?loc=LICH_SU&kichThuoc={n}", SO_DONG_LICH_SU)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(KIEU_LICH_HEN))).noiDung();
    }

    /** Chi tiết 1 lịch hẹn của người cầm {@code token}, theo token phiếu khám (không phải mã ECL). */
    public ChiTietLichHen chiTietLichHen(String token, String maPhieuKham) {
        return DuLieuPhongKhamClient.duLieu(DuLieuPhongKhamClient.goi("booking-service", () -> booking.get()
                .uri("/api/booking/lich-hen/cua-toi/{ma}", maPhieuKham)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(KIEU_CHI_TIET_LICH_HEN)));
    }

    /** Hồ sơ, email tài khoản của người cầm {@code token}, để điền form đặt lịch cho bản thân. */
    public ThongTinDatLich thongTinDatLich(String token) {
        return DuLieuPhongKhamClient.duLieu(DuLieuPhongKhamClient.goi("booking-service", () -> booking.get()
                .uri("/api/booking/thong-tin-dat-lich/cua-toi")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(KIEU_THONG_TIN_DAT_LICH)));
    }

    /**
     * Đặt lịch bằng JWT của người chat. IP của người chat đi trong X-Forwarded-For: booking-service đếm giới hạn đặt
     * lịch theo phần tử cuối của header này, và chatbot gọi thẳng booking-service (không qua gateway).
     *
     * @throws DatLichBiTuChoi       booking-service trả 4xx
     * @throws KhongRoKetQuaDatLich  hết thời gian chờ phản hồi
     * @throws KhongTraCuuDuoc       5xx hoặc không gọi được
     */
    public DatLichDaDat datLich(String token, String diaChiIp, DatLichBody body) {
        try {
            PhanHoiApi<DatLichDaDat> phanHoi = bookingDatLich.post()
                    .uri("/api/booking/lich-hen")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .headers(headers -> {
                        if (diaChiIp != null && !diaChiIp.isBlank()) {
                            headers.set(X_FORWARDED_FOR, diaChiIp);
                        }
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(KIEU_DAT_LICH);
            return DuLieuPhongKhamClient.duLieu(phanHoi);
        } catch (RestClientResponseException ex) {
            int maHttp = ex.getStatusCode().value();
            if (ex.getStatusCode().is4xxClientError()) {
                throw biTuChoi(ex);
            }
            log.warn("booking-service trả HTTP {} khi chatbot đặt lịch", maHttp);
            throw new KhongTraCuuDuoc();
        } catch (ResourceAccessException ex) {
            if (ex.getCause() instanceof SocketTimeoutException) {
                log.warn("Hết thời gian chờ booking-service khi chatbot đặt lịch");
                throw new KhongRoKetQuaDatLich();
            }
            log.warn("Không gọi được booking-service khi chatbot đặt lịch ({})", ex.getClass().getSimpleName());
            throw new KhongTraCuuDuoc();
        } catch (RestClientException ex) {
            log.warn("Không gọi được booking-service khi chatbot đặt lịch ({})", ex.getClass().getSimpleName());
            throw new KhongTraCuuDuoc();
        }
    }

    /** Đọc maLoi, thongDiep từ thân lỗi {@link PhanHoiApi}; thân không đọc được thì mã rỗng. Không ghi thân ra log. */
    private DatLichBiTuChoi biTuChoi(RestClientResponseException ex) {
        String maLoi = null;
        String thongDiep = null;
        try {
            JsonNode goc = jsonMapper.readTree(ex.getResponseBodyAsString(StandardCharsets.UTF_8));
            maLoi = chuoi(goc, "maLoi");
            thongDiep = chuoi(goc, "thongDiep");
        } catch (JacksonException | IllegalArgumentException ex2) {
            // Thân không phải JSON: giữ mã rỗng
        }
        log.info("booking-service từ chối lịch chatbot đặt: HTTP {} {}", ex.getStatusCode().value(), maLoi);
        return new DatLichBiTuChoi(maLoi, thongDiep);
    }

    private static String chuoi(JsonNode goc, String ten) {
        JsonNode giaTri = goc == null ? null : goc.get(ten);
        return giaTri != null && giaTri.isString() ? giaTri.asString() : null;
    }

}
