package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import iuh.fit.se.eclinic.booking.dto.response.CaBoQua;
import iuh.fit.se.eclinic.booking.dto.response.KetQuaHuyCaCuaBacSiResponse;
import iuh.fit.se.eclinic.booking.dto.response.KetQuaKhoiPhucCaResponse;
import iuh.fit.se.eclinic.booking.repository.LichLamViecRepository;
import iuh.fit.se.eclinic.booking.repository.LichSuCaLamViecRepository;
import iuh.fit.se.eclinic.booking.repository.LichSuCaLamViecRepository.CaChoKhoiPhuc;
import iuh.fit.se.eclinic.booking.service.NgungCongTacService;
import iuh.fit.se.eclinic.booking.service.QuanLyCaService;
import iuh.fit.se.eclinic.booking.service.QuanLyCaService.KetQuaKhoiPhucCa;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Không có transaction ở đây: mỗi ca hủy / khôi phục trong transaction riêng của {@link QuanLyCaService}, nên 1 ca lỗi
 * không kéo theo các ca khác.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NgungCongTacServiceImpl implements NgungCongTacService {

    private final LichLamViecRepository lichLamViecRepository;
    private final LichSuCaLamViecRepository lichSuCaLamViecRepository;
    private final QuanLyCaService quanLyCaService;
    private final MessageSource messageSource;

    @Override
    public KetQuaHuyCaCuaBacSiResponse huyCaSapToi(Long idBacSi, Long idTaiKhoanQuanTri, String lyDo) {
        // Kiểm tra quyền 1 lần ở đây để tài khoản sai báo lỗi ngay cả khi bác sĩ không còn ca nào
        quanLyCaService.layQuanTriVien(idTaiKhoanQuanTri);
        LocalDateTime bayGio = LocalDateTime.now();
        List<Long> idCacCa = lichLamViecRepository.timIdCaSapToiCuaBacSi(idBacSi, bayGio.toLocalDate(),
                bayGio.toLocalTime());
        int soCa = 0;
        int soLichHen = 0;
        for (Long idCa : idCacCa) {
            try {
                soLichHen += quanLyCaService.huyKhongBaoBacSi(idTaiKhoanQuanTri, idCa, lyDo);
                soCa++;
            } catch (LoiNghiepVu ex) {
                // Ca vừa bắt đầu hoặc vừa bị người khác hủy trong lúc đang chạy: bỏ qua, các ca còn lại vẫn hủy
                if (ex.getMaLoi() != MaLoi.CA_KHONG_SUA_DUOC && ex.getMaLoi() != MaLoi.KHONG_TIM_THAY) {
                    throw ex;
                }
            }
        }
        log.info("Bác sĩ id={} ngừng công tác: hủy {} ca sắp tới, {} lịch hẹn cần đổi lịch", idBacSi, soCa, soLichHen);
        return new KetQuaHuyCaCuaBacSiResponse(soCa, soLichHen);
    }

    @Override
    public KetQuaKhoiPhucCaResponse khoiPhucCa(Long idBacSi, Long idTaiKhoanQuanTri) {
        Long idQuanTriVien = quanLyCaService.layQuanTriVien(idTaiKhoanQuanTri).getId();
        LocalDateTime bayGio = LocalDateTime.now();
        List<Long> idCacCa = lichSuCaLamViecRepository
                .timCaChoKhoiPhuc(idBacSi, bayGio.toLocalDate(), bayGio.toLocalTime()).stream()
                .map(CaChoKhoiPhuc::getIdLichLamViec)
                .toList();
        return khoiPhucCuaBacSi(idBacSi, idCacCa, idQuanTriVien, bayGio);
    }

    @Override
    public void khoiPhucCaConSot() {
        LocalDateTime bayGio = LocalDateTime.now();
        // Mỗi bác sĩ: các ca theo ngày, giờ; ghi tên quản trị viên đã cho bác sĩ đó ngừng công tác
        Map<Long, List<CaChoKhoiPhuc>> theoBacSi = new LinkedHashMap<>();
        for (CaChoKhoiPhuc ca : lichSuCaLamViecRepository.timCaChoKhoiPhuc(null, bayGio.toLocalDate(),
                bayGio.toLocalTime())) {
            theoBacSi.computeIfAbsent(ca.getIdBacSi(), id -> new ArrayList<>()).add(ca);
        }
        theoBacSi.forEach((idBacSi, cacCa) -> {
            // Ca của 1 bác sĩ có thể do nhiều quản trị viên hủy (ngừng công tác nhiều lần): mỗi ca ghi đúng người đã hủy
            int soCa = 0;
            int soDoiPhong = 0;
            int soLichHen = 0;
            List<CaBoQua> boQua = new ArrayList<>();
            for (CaChoKhoiPhuc ca : cacCa) {
                KetQuaKhoiPhucCaResponse ketQua = khoiPhucCuaBacSi(null, List.of(ca.getIdLichLamViec()),
                        ca.getIdQuanTriVien(), bayGio);
                soCa += ketQua.soCaKhoiPhuc();
                soDoiPhong += ketQua.soCaDoiPhong();
                soLichHen += ketQua.soLichHenKhoiPhuc();
                boQua.addAll(ketQua.cacCaBoQua());
            }
            ghiLog(idBacSi, new KetQuaKhoiPhucCaResponse(soCa, soDoiPhong, soLichHen, boQua));
        });
    }

    /**
     * Khôi phục lần lượt các ca, mỗi ca 1 transaction.
     *
     * @param idBacSi null: không ghi log (nơi gọi gộp kết quả rồi ghi)
     */
    private KetQuaKhoiPhucCaResponse khoiPhucCuaBacSi(Long idBacSi, List<Long> idCacCa, Long idQuanTriVien,
            LocalDateTime bayGio) {
        int soCa = 0;
        int soDoiPhong = 0;
        int soLichHen = 0;
        List<CaBoQua> boQua = new ArrayList<>();
        for (Long idCa : idCacCa) {
            try {
                KetQuaKhoiPhucCa ketQua = quanLyCaService.khoiPhucCaDaHuy(idCa, idQuanTriVien, bayGio);
                if (ketQua.daKhoiPhuc()) {
                    soCa++;
                    soDoiPhong += ketQua.doiPhong() ? 1 : 0;
                    soLichHen += ketQua.soLichHen();
                } else if (ketQua.boQua() != null) {
                    boQua.add(ketQua.boQua());
                }
            } catch (LoiNghiepVu ex) {
                // Ca vừa bị xoá / dữ liệu không hợp lệ: ghi lại rồi xét ca kế tiếp
                String lyDo = messageSource.getMessage(ex.getKhoaThongDiep(), ex.getThamSo(), ex.getKhoaThongDiep(),
                        NgonNgu.hienTai().locale());
                log.warn("Khôi phục ca id={} thất bại: {}", idCa, lyDo);
                boQua.add(new CaBoQua(idCa, null, null, null, null, lyDo));
            }
        }
        KetQuaKhoiPhucCaResponse ketQua = new KetQuaKhoiPhucCaResponse(soCa, soDoiPhong, soLichHen, boQua);
        if (idBacSi != null) {
            ghiLog(idBacSi, ketQua);
        }
        return ketQua;
    }

    private static void ghiLog(Long idBacSi, KetQuaKhoiPhucCaResponse ketQua) {
        log.info("Khôi phục ca: bác sĩ id={} khôi phục {} ca ({} đổi phòng), {} lịch hẹn, bỏ qua {} ca", idBacSi,
                ketQua.soCaKhoiPhuc(), ketQua.soCaDoiPhong(), ketQua.soLichHenKhoiPhuc(), ketQua.cacCaBoQua().size());
        for (CaBoQua ca : ketQua.cacCaBoQua()) {
            log.info("Khôi phục ca: bỏ qua ca id={} ({} {}-{}, {}): {}", ca.idLichLamViec(), ca.ngay(), ca.gioBatDau(),
                    ca.gioKetThuc(), ca.tenPhong(), ca.lyDo());
        }
    }

}
