package iuh.fit.se.eclinic.catalog.client;

import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import iuh.fit.se.eclinic.catalog.config.DichVuNoiBoProperties;
import iuh.fit.se.eclinic.catalog.dto.response.KetQuaCongTacLaiResponse.CaBoQua;
import iuh.fit.se.eclinic.common.dto.PhanHoiApi;
import iuh.fit.se.eclinic.common.security.KhoaNoiBo;

/** Gọi API nội bộ /noi-bo/bac-si của booking-service, vì ca và lịch hẹn thuộc booking-service. */
@Component
public class LichLamViecClient {

    private static final String DICH_VU = "booking-service";
    private static final ParameterizedTypeReference<PhanHoiApi<KetQuaHuyCa>> KIEU_TRA_VE =
            new ParameterizedTypeReference<>() {
            };

    private static final ParameterizedTypeReference<PhanHoiApi<KetQuaKhoiPhucCa>> KIEU_KHOI_PHUC =
            new ParameterizedTypeReference<>() {
            };

    public record KetQuaHuyCa(int soCaDaHuy, int soLichHenCanDoi) {
    }

    /** Như KetQuaKhoiPhucCaResponse của booking-service. */
    public record KetQuaKhoiPhucCa(int soCaKhoiPhuc, int soCaDoiPhong, int soLichHenKhoiPhuc,
            List<CaBoQua> cacCaBoQua) {
    }

    private final RestClient restClient;

    public LichLamViecClient(DichVuNoiBoProperties properties, KhoaNoiBo khoaNoiBo) {
        this.restClient = GoiNoiBo.taoRestClient(properties.bookingUrl(), properties, khoaNoiBo);
    }

    /** Hủy mọi ca chưa bắt đầu của bác sĩ. Gọi lại được: lần sau chỉ hủy những ca còn sót. */
    public KetQuaHuyCa huyCaSapToi(Long idBacSi, Long idTaiKhoanQuanTri, String lyDo) {
        PhanHoiApi<KetQuaHuyCa> ketQua = GoiNoiBo.goi(DICH_VU, () -> restClient.post()
                .uri("/noi-bo/bac-si/{id}/huy-ca-sap-toi", idBacSi)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("idTaiKhoanQuanTri", idTaiKhoanQuanTri, "lyDo", lyDo))
                .retrieve()
                .body(KIEU_TRA_VE));
        return ketQua.duLieu();
    }

    /** Khôi phục các ca đã hủy khi bác sĩ ngừng công tác. Gọi lại được: ca đã khôi phục không bị đụng tới nữa. */
    public KetQuaKhoiPhucCa khoiPhucCa(Long idBacSi, Long idTaiKhoanQuanTri) {
        PhanHoiApi<KetQuaKhoiPhucCa> ketQua = GoiNoiBo.goi(DICH_VU, () -> restClient.post()
                .uri("/noi-bo/bac-si/{id}/khoi-phuc-ca", idBacSi)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("idTaiKhoanQuanTri", idTaiKhoanQuanTri))
                .retrieve()
                .body(KIEU_KHOI_PHUC));
        return ketQua.duLieu();
    }

}
