package iuh.fit.se.eclinic.notification.service.impl;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import iuh.fit.se.eclinic.common.entity.notification.SmsGui;
import iuh.fit.se.eclinic.common.enums.TrangThaiEmail;
import iuh.fit.se.eclinic.notification.config.SmsProperties;
import iuh.fit.se.eclinic.notification.dto.request.TaoSmsRequest;
import iuh.fit.se.eclinic.notification.dto.response.KetQuaNhanThongBaoResponse;
import iuh.fit.se.eclinic.notification.repository.SmsGuiRepository;
import iuh.fit.se.eclinic.notification.service.SmsService;
import iuh.fit.se.eclinic.notification.sms.ESmsGateway;
import iuh.fit.se.eclinic.notification.sms.ZunoySmsGateway;
import iuh.fit.se.eclinic.notification.sms.MauSms;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j @Service @RequiredArgsConstructor
public class SmsServiceImpl implements SmsService {
    private static final int DO_DAI_LOI = 100;
    private final SmsGuiRepository repository;
    private final MauSms mauSms;
    private final ESmsGateway esmsGateway;
    private final ZunoySmsGateway zunoyGateway;
    private final SmsProperties properties;

    @Override @Transactional
    public KetQuaNhanThongBaoResponse nhan(List<TaoSmsRequest> requests) {
        int created = 0; LocalDateTime now = LocalDateTime.now(); Set<String> batch = new HashSet<>();
        for (TaoSmsRequest request : requests) {
            if (!batch.add(request.maNguon()) || repository.existsByMaNguon(request.maNguon())) continue;
            // Soạn trước để lỗi mẫu được trả về cho booking-service, không nằm mãi trong queue.
            mauSms.soan(request.khoaMau(), request.thamSo(), request.ngonNgu());
            SmsGui sms = new SmsGui(); sms.setMaNguon(request.maNguon()); sms.setSoDienThoaiNhan(request.soDienThoaiNhan());
            sms.setNgonNgu(request.ngonNgu()); sms.setKhoaMau(request.khoaMau()); sms.setThamSo(request.thamSo());
            sms.setIdLichHen(request.idLichHen()); sms.setLanThuKeTiep(now); repository.save(sms); created++;
        }
        return new KetQuaNhanThongBaoResponse(created, requests.size() - created);
    }

    @Override public int guiDangCho() {
        List<SmsGui> due = repository.findByTrangThaiAndLanThuKeTiepLessThanEqualOrderByIdAsc(
                TrangThaiEmail.CHO_GUI, LocalDateTime.now(), Limit.of(properties.kichThuocLo()));
        int sent = 0;
        for (SmsGui sms : due) {
            try {
                String content = mauSms.soan(sms.getKhoaMau(), sms.getThamSo(), sms.getNgonNgu());
                String providerId = switch (properties.provider()) {
                    case ESMS -> esmsGateway.gui(sms.getSoDienThoaiNhan(), content, sms.getMaNguon());
                    case ZUNOY -> zunoyGateway.gui(sms.getSoDienThoaiNhan(), content, sms.getMaNguon());
                };
                repository.danhDauDaGui(sms.getId(), LocalDateTime.now());
                log.info("Provider {} đã tiếp nhận SMS id={} providerId={}",
                        properties.provider(), sms.getId(), providerId);
                sent++;
            } catch (RuntimeException ex) { ghiLoi(sms, ex); }
        }
        return sent;
    }

    private void ghiLoi(SmsGui sms, RuntimeException ex) {
        // Ghi cả thông điệp lỗi; trước đây chỉ ghi SimpleName nên mọi lỗi đều hiện
        // thành IllegalStateException và không biết nguyên nhân thực tế.
        String detail = ex.getMessage();
        if (detail == null || detail.isBlank()) detail = ex.getClass().getSimpleName();
        detail = detail.replaceAll("[\\r\\n\\t]+", " ")
                .replaceAll("(?i)(ApiKey|SecretKey)\\s*([:=])\\s*[^,;\\s]+", "$1$2***")
                .replaceAll("(?i)Bearer\\s+[^\\s,;\\\"']+", "Bearer ***")
                .trim();
        String error = ex.getClass().getSimpleName() + ": " + detail;
        if (error.length() > DO_DAI_LOI) error = error.substring(0, DO_DAI_LOI);

        int attempts = sms.getSoLanThu() + 1;
        List<Duration> waits = properties.cacLanCho();
        if (attempts > waits.size()) {
            repository.ghiLoi(sms.getId(), attempts, TrangThaiEmail.THAT_BAI,
                    sms.getLanThuKeTiep(), error);
            log.error("Bỏ SMS id={} sau {} lần lỗi ({})", sms.getId(), attempts, error);
        } else {
            repository.ghiLoi(sms.getId(), attempts, TrangThaiEmail.CHO_GUI,
                    LocalDateTime.now().plus(waits.get(attempts - 1)), error);
            log.warn("SMS id={} gửi lỗi ({}), sẽ thử lại", sms.getId(), error);
        }
    }
    @Override public int donDaXong() {
        return repository.xoaDaXongTruoc(LocalDateTime.now().minusDays(properties.soNgayGiu()));
    }
}
