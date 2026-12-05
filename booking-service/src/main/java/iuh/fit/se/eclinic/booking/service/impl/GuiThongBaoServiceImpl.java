package iuh.fit.se.eclinic.booking.service.impl;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import iuh.fit.se.eclinic.booking.client.ThongBaoClient;
import iuh.fit.se.eclinic.booking.client.ThongBaoClient.EmailCanGui;
import iuh.fit.se.eclinic.booking.client.ThongBaoClient.SmsCanGui;
import iuh.fit.se.eclinic.booking.client.ThongBaoClient.ThongBaoCanGui;
import iuh.fit.se.eclinic.booking.repository.SuKienThongBaoRepository;
import iuh.fit.se.eclinic.booking.service.GuiThongBaoService;
import iuh.fit.se.eclinic.common.entity.booking.SuKienThongBao;
import iuh.fit.se.eclinic.common.enums.KenhThongBao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Không có {@code @Transactional}: lời gọi sang notification-service không nằm trong transaction DB. */
@Slf4j
@Service
@RequiredArgsConstructor
public class GuiThongBaoServiceImpl implements GuiThongBaoService {

    /** Tiền tố của maNguon: notification-service nhận sự kiện từ nhiều service, mỗi service 1 dãy id riêng. */
    private static final String NGUON = "booking:";
    /** 1 dòng bị notification-service từ chối (4xx) đủ số lần này thì bỏ qua, không để nó chặn các dòng sau. */
    private static final int SO_LAN_LOI_TOI_DA = 3;
    private static final Duration GIU_DA_GUI = Duration.ofDays(7);

    private final SuKienThongBaoRepository suKienThongBaoRepository;
    private final ThongBaoClient thongBaoClient;

    /** Chỉ ghi log khi chuyển trạng thái, để notification-service ngừng lâu không làm đầy log. */
    private boolean dangMatKetNoi;

    @Override
    public int guiDangCho() {
        List<SuKienThongBao> choGui = suKienThongBaoRepository
                .findTop100ByNgayGuiIsNullAndSoLanLoiLessThanOrderByIdAsc(SO_LAN_LOI_TOI_DA);
        if (choGui.isEmpty()) {
            return 0;
        }
        List<Long> daGui = new ArrayList<>();
        // 3 kênh độc lập: lỗi email không được chặn việc chuyển SMS sang notification-service.
        boolean thongSuot = guiLo(theoKenh(choGui, KenhThongBao.CHUONG),
                lo -> thongBaoClient.gui(lo.stream().map(GuiThongBaoServiceImpl::toCanGui).toList()), daGui)
                & guiLo(theoKenh(choGui, KenhThongBao.EMAIL),
                lo -> thongBaoClient.guiEmail(lo.stream().map(GuiThongBaoServiceImpl::toEmailCanGui).toList()),
                daGui)
                & guiLo(theoKenh(choGui, KenhThongBao.SMS),
                lo -> thongBaoClient.guiSms(lo.stream().map(GuiThongBaoServiceImpl::toSmsCanGui).toList()), daGui);
        if (thongSuot && dangMatKetNoi) {
            dangMatKetNoi = false;
            log.info("Đã gửi lại được thông báo sang notification-service");
        }
        if (!daGui.isEmpty()) {
            suKienThongBaoRepository.danhDauDaGui(daGui, LocalDateTime.now());
        }
        return daGui.size();
    }

    private static List<SuKienThongBao> theoKenh(List<SuKienThongBao> choGui, KenhThongBao kenh) {
        return choGui.stream().filter(suKien -> suKien.getKenh() == kenh).toList();
    }

    /** Gửi 1 lô cùng kênh; dòng đã được nhận thêm vào {@code daGui}. */
    private boolean guiLo(List<SuKienThongBao> lo, Consumer<List<SuKienThongBao>> gui, List<Long> daGui) {
        if (lo.isEmpty()) {
            return true;
        }
        try {
            gui.accept(lo);
            lo.forEach(suKien -> daGui.add(suKien.getId()));
            return true;
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden ex) {
            // Sai khoá nội bộ: lỗi cấu hình của cả 2 service, không phải của từng dòng
            baoMatKetNoi("HTTP " + ex.getStatusCode().value() + " (kiểm tra INTERNAL_API_KEY)");
            return false;
        } catch (HttpClientErrorException ex) {
            // Cả lô bị từ chối vì có dòng sai: gửi từng dòng để tìm ra, các dòng đúng vẫn đi
            return guiTungDong(lo, gui, daGui);
        } catch (RestClientException ex) {
            baoMatKetNoi(ex.getClass().getSimpleName());
            return false;
        }
    }

    private boolean guiTungDong(List<SuKienThongBao> lo, Consumer<List<SuKienThongBao>> gui, List<Long> daGui) {
        for (SuKienThongBao suKien : lo) {
            try {
                gui.accept(List.of(suKien));
                daGui.add(suKien.getId());
            } catch (HttpClientErrorException ex) {
                suKienThongBaoRepository.tangSoLanLoi(suKien.getId());
                // Không ghi nội dung thông báo ra log (có họ tên bệnh nhân, địa chỉ email)
                log.warn("notification-service từ chối sự kiện thông báo id={} (HTTP {}), lần {}/{}", suKien.getId(),
                        ex.getStatusCode().value(), suKien.getSoLanLoi() + 1, SO_LAN_LOI_TOI_DA);
            } catch (RestClientException ex) {
                baoMatKetNoi(ex.getClass().getSimpleName());
                return false;
            }
        }
        return true;
    }

    private void baoMatKetNoi(String lyDo) {
        if (!dangMatKetNoi) {
            dangMatKetNoi = true;
            log.warn("Chưa gửi được thông báo sang notification-service ({}); các thông báo nằm chờ và được gửi lại", lyDo);
        }
    }

    private static ThongBaoCanGui toCanGui(SuKienThongBao suKien) {
        return new ThongBaoCanGui(NGUON + suKien.getId(), suKien.getLoai(), suKien.getIdTaiKhoan(),
                suKien.getIdLichHen(), suKien.getIdYeuCau(), suKien.getKhoaMau(), suKien.getThamSo(),
                suKien.getNoiDung());
    }

    private static SmsCanGui toSmsCanGui(SuKienThongBao suKien) {
        return new SmsCanGui("booking-sms:" + suKien.getId(), suKien.getSoDienThoaiNhan(), suKien.getNgonNgu(),
                suKien.getKhoaMau(), suKien.getThamSo(), suKien.getIdLichHen());
    }

    private static EmailCanGui toEmailCanGui(SuKienThongBao suKien) {
        return new EmailCanGui(NGUON + suKien.getId(), suKien.getEmailNhan(), suKien.getNgonNgu(), suKien.getKhoaMau(),
                suKien.getThamSo(), suKien.getIdLichHen(), suKien.getTepLich());
    }

    @Override
    public int donDaGui() {
        return suKienThongBaoRepository.xoaDaGuiTruoc(LocalDateTime.now().minus(GIU_DA_GUI));
    }

}
