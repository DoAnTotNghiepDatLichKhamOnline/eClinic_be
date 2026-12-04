package iuh.fit.se.eclinic.booking.service.impl;

import java.util.Locale;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import iuh.fit.se.eclinic.booking.config.TraCuuPhieuKhamProperties;
import iuh.fit.se.eclinic.booking.service.GioiHanTraCuuPhieuKhamService;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class GioiHanTraCuuPhieuKhamServiceImpl implements GioiHanTraCuuPhieuKhamService {

    private static final String TIEN_TO_IP = "tra-cuu-phieu:ip:";
    private static final String TIEN_TO_MA = "tra-cuu-phieu:ma:";

    private final StringRedisTemplate redisTemplate;
    private final TraCuuPhieuKhamProperties properties;

    @Override
    public void kiemTraKhoa(String maTraCuu, String diaChiIp) {
        long conLaiGiay;
        try {
            Long theoIp = conLaiNeuBiKhoa(khoaIp(diaChiIp), properties.soLanSaiToiDaMoiIp());
            Long theoMa = theoIp != null ? null : conLaiNeuBiKhoa(khoaMa(maTraCuu), properties.soLanSaiToiDaMoiMa());
            if (theoIp == null && theoMa == null) {
                return;
            }
            conLaiGiay = theoIp != null ? theoIp : theoMa;
        } catch (RuntimeException ex) {
            log.warn("Không đọc được số lần tra cứu phiếu khám sai trên Redis, bỏ qua giới hạn: {}", ex.getMessage());
            return;
        }
        // Làm tròn lên: còn 61 giây thì báo 2 phút
        long conLaiPhut = Math.max(1, (conLaiGiay + 59) / 60);
        throw new LoiNghiepVu(MaLoi.GUI_LAI_QUA_NHANH, "loi.GUI_LAI_QUA_NHANH.traCuuPhieuKham",
                String.valueOf(conLaiPhut));
    }

    @Override
    public void ghiNhanSai(String maTraCuu, String diaChiIp) {
        try {
            tang(khoaIp(diaChiIp));
            tang(khoaMa(maTraCuu));
        } catch (RuntimeException ex) {
            log.warn("Không đếm được lần tra cứu phiếu khám sai trên Redis, bỏ qua giới hạn: {}", ex.getMessage());
        }
    }

    @Override
    public void xoa(String maTraCuu) {
        try {
            redisTemplate.delete(khoaMa(maTraCuu));
        } catch (RuntimeException ex) {
            log.warn("Không xoá được số lần tra cứu phiếu khám sai trên Redis: {}", ex.getMessage());
        }
    }

    /** Số giây còn bị khoá, hoặc null nếu chưa tới giới hạn. */
    private Long conLaiNeuBiKhoa(String khoa, int toiDa) {
        String giaTri = redisTemplate.opsForValue().get(khoa);
        long soLanSai = giaTri == null ? 0 : Long.parseLong(giaTri);
        if (soLanSai < toiDa) {
            return null;
        }
        Long ttl = redisTemplate.getExpire(khoa);
        return ttl == null || ttl <= 0 ? properties.cuaSo().toSeconds() : ttl;
    }

    private void tang(String khoa) {
        Long soLan = redisTemplate.opsForValue().increment(khoa);
        // TTL < 0: INCR xong mà chưa kịp EXPIRE (service chết giữa chừng) thì đặt lại, tránh khoá mãi không hết hạn
        if (Long.valueOf(1).equals(soLan) || conThieuTtl(khoa)) {
            redisTemplate.expire(khoa, properties.cuaSo());
        }
    }

    private boolean conThieuTtl(String khoa) {
        Long ttl = redisTemplate.getExpire(khoa);
        return ttl != null && ttl < 0;
    }

    private static String khoaIp(String diaChiIp) {
        return TIEN_TO_IP + diaChiIp;
    }

    private static String khoaMa(String maTraCuu) {
        return TIEN_TO_MA + maTraCuu.trim().toUpperCase(Locale.ROOT);
    }

}
