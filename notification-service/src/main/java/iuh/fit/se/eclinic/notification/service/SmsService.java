package iuh.fit.se.eclinic.notification.service;
import java.util.List;
import iuh.fit.se.eclinic.notification.dto.request.TaoSmsRequest;
import iuh.fit.se.eclinic.notification.dto.response.KetQuaNhanThongBaoResponse;
public interface SmsService {
    KetQuaNhanThongBaoResponse nhan(List<TaoSmsRequest> danhSach);
    int guiDangCho();
    int donDaXong();
}
