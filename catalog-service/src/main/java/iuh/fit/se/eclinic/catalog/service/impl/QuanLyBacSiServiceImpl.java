package iuh.fit.se.eclinic.catalog.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import iuh.fit.se.eclinic.catalog.client.LichLamViecClient;
import iuh.fit.se.eclinic.catalog.client.LichLamViecClient.KetQuaHuyCa;
import iuh.fit.se.eclinic.catalog.client.LichLamViecClient.KetQuaKhoiPhucCa;
import iuh.fit.se.eclinic.catalog.client.TaiKhoanClient;
import iuh.fit.se.eclinic.catalog.dto.request.SuaBacSiRequest;
import iuh.fit.se.eclinic.catalog.dto.request.ThemBacSiRequest;
import iuh.fit.se.eclinic.catalog.dto.response.AnhHuongNgungCongTacResponse;
import iuh.fit.se.eclinic.catalog.dto.response.BacSiLuaChonResponse;
import iuh.fit.se.eclinic.catalog.dto.response.BacSiQuanTriResponse;
import iuh.fit.se.eclinic.catalog.dto.response.HoSoBacSiQuanTriResponse;
import iuh.fit.se.eclinic.catalog.dto.response.KetQuaCongTacLaiResponse;
import iuh.fit.se.eclinic.catalog.dto.response.KetQuaNgungCongTacResponse;
import iuh.fit.se.eclinic.catalog.mapper.BacSiMapper;
import iuh.fit.se.eclinic.catalog.repository.BacSiRepository;
import iuh.fit.se.eclinic.catalog.repository.ChuyenKhoaRepository;
import iuh.fit.se.eclinic.catalog.repository.LichHenChiDocRepository;
import iuh.fit.se.eclinic.catalog.repository.LichHenChiDocRepository.SoLuotTheoBacSi;
import iuh.fit.se.eclinic.catalog.repository.LichLamViecChiDocRepository;
import iuh.fit.se.eclinic.catalog.repository.LichLamViecChiDocRepository.SoCaTheoBacSi;
import iuh.fit.se.eclinic.catalog.service.HoSoBacSiService;
import iuh.fit.se.eclinic.catalog.service.QuanLyBacSiService;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.entity.catalog.BacSi;
import iuh.fit.se.eclinic.common.entity.catalog.ChuyenKhoa;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.TrangThaiBacSi;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Không đặt {@code @Transactional} ở method: không giữ khoá dòng trong lúc gọi HTTP sang service khác. */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuanLyBacSiServiceImpl implements QuanLyBacSiService {

    private final BacSiRepository bacSiRepository;
    private final ChuyenKhoaRepository chuyenKhoaRepository;
    private final LichHenChiDocRepository lichHenChiDocRepository;
    private final LichLamViecChiDocRepository lichLamViecChiDocRepository;
    private final TaiKhoanClient taiKhoanClient;
    private final LichLamViecClient lichLamViecClient;
    private final HoSoBacSiService hoSoBacSiService;
    private final BacSiMapper bacSiMapper;
    private final TransactionTemplate giaoDich;
    private final EntityManager entityManager;

    @Override
    public TrangDuLieu<BacSiQuanTriResponse> danhSach(String tuKhoa, Long idChuyenKhoa, TrangThaiBacSi trangThai,
            int trang, int kichThuoc) {
        Page<BacSi> ketQua = bacSiRepository.timChoQuanTri(BacSiServiceImpl.mauTen(tuKhoa), idChuyenKhoa, trangThai,
                PageRequest.of(trang, kichThuoc));
        List<Long> idCacBacSi = ketQua.getContent().stream().map(BacSi::getId).toList();
        Map<Long, Long> soLuotDaKham = idCacBacSi.isEmpty() ? Map.of()
                : lichHenChiDocRepository.demDaKham(idCacBacSi).stream()
                        .collect(Collectors.toMap(SoLuotTheoBacSi::getIdBacSi, SoLuotTheoBacSi::getSoLuot));
        LocalDateTime bayGio = LocalDateTime.now();
        Map<Long, Long> soCaSapToi = idCacBacSi.isEmpty() ? Map.of()
                : lichLamViecChiDocRepository.demCaSapToiTheoBacSi(idCacBacSi, bayGio.toLocalDate(),
                        bayGio.toLocalTime()).stream()
                        .collect(Collectors.toMap(SoCaTheoBacSi::getIdBacSi, SoCaTheoBacSi::getSoCa));
        return TrangDuLieu.tu(ketQua.map(bacSi -> bacSiMapper.toDongQuanTri(bacSi,
                soLuotDaKham.getOrDefault(bacSi.getId(), 0L), soCaSapToi.getOrDefault(bacSi.getId(), 0L))));
    }

    @Override
    public List<BacSiLuaChonResponse> luaChon() {
        // join fetch đã tải mọi thứ mapper đọc, như danhSach
        return bacSiRepository.timChoLuaChon().stream().map(bacSiMapper::toLuaChon).toList();
    }

    @Override
    public HoSoBacSiQuanTriResponse them(ThemBacSiRequest request) {
        Long idChuyenKhoa = request.idChuyenKhoa();
        String soGiayPhep = bacSiMapper.chuanHoa(request.soGiayPhep());
        HoSoBacSiServiceImpl.kiemTraNamBatDauHanhNghe(request.namBatDauHanhNghe());
        if (!chuyenKhoaRepository.existsById(idChuyenKhoa)) {
            throw new LoiKhongTimThay("ChuyenKhoa", idChuyenKhoa);
        }
        if (soGiayPhep != null && bacSiRepository.existsBySoGiayPhep(soGiayPhep)) {
            throw new LoiNghiepVu(MaLoi.SO_GIAY_PHEP_DA_TON_TAI);
        }
        // Hồ sơ đã được kiểm tra hết ở @Valid và ở trên, trước khi tài khoản tồn tại (email chào mừng không thu hồi được)
        // Tài khoản trước (identity-service kiểm tra email, số điện thoại), hồ sơ bác sĩ sau
        Long idTaiKhoan = taiKhoanClient.taoTaiKhoanBacSi(request.hoTen().trim(), request.email().trim(),
                bacSiMapper.chuanHoa(request.soDienThoai()));
        Long idBacSi;
        try {
            idBacSi = giaoDich.execute(trangThai -> {
                BacSi bacSi = new BacSi();
                bacSi.setTaiKhoan(entityManager.getReference(TaiKhoan.class, idTaiKhoan));
                bacSi.setChuyenKhoa(entityManager.getReference(ChuyenKhoa.class, idChuyenKhoa));
                bacSi.setSoGiayPhep(soGiayPhep);
                bacSiMapper.capNhatHoSo(bacSi, request.hoSoBanDau());
                return bacSiRepository.saveAndFlush(bacSi).getId();
            });
        } catch (RuntimeException ex) {
            xoaTaiKhoanVuaTao(idTaiKhoan);
            // Chuyên khoa vừa bị xoá hoặc số giấy phép vừa bị người khác dùng: khoá của bảng chặn
            if (ex instanceof DataIntegrityViolationException) {
                throw new LoiNghiepVu(MaLoi.XUNG_DOT_DU_LIEU,
                        "loi.XUNG_DOT_DU_LIEU.bacSiVuaThayDoi");
            }
            throw ex;
        }
        log.info("Thêm bác sĩ id={} (tài khoản id={})", idBacSi, idTaiKhoan);
        return hoSoBacSiService.layHoSo(idBacSi);
    }

    /** Không để lại tài khoản bác sĩ không có hồ sơ. Xoá không được thì chỉ ghi log: lỗi gốc mới là lỗi cần báo. */
    private void xoaTaiKhoanVuaTao(Long idTaiKhoan) {
        try {
            taiKhoanClient.xoaTaiKhoanBacSi(idTaiKhoan);
        } catch (RuntimeException ex) {
            log.error("Không tạo được hồ sơ bác sĩ và cũng không xoá được tài khoản id={} vừa tạo; cần xoá tay",
                    idTaiKhoan, ex);
        }
    }

    @Override
    public HoSoBacSiQuanTriResponse sua(Long idBacSi, SuaBacSiRequest request) {
        BacSi bacSi = timBacSi(idBacSi);
        TaiKhoan taiKhoan = bacSi.getTaiKhoan();
        Long idChuyenKhoa = request.idChuyenKhoa();
        String hoTen = request.hoTen().trim();
        String soDienThoai = bacSiMapper.chuanHoa(request.soDienThoai());
        String soGiayPhep = bacSiMapper.chuanHoa(request.soGiayPhep());
        boolean doiChuyenKhoa = !bacSi.getChuyenKhoa().getId().equals(idChuyenKhoa);

        // Kiểm tra hết trước khi gọi identity-service, để lỗi thường gặp không làm thay đổi dở dang
        if (doiChuyenKhoa) {
            if (!chuyenKhoaRepository.existsById(idChuyenKhoa)) {
                throw new LoiKhongTimThay("ChuyenKhoa", idChuyenKhoa);
            }
            kiemTraKhongConCaSapToi(idBacSi);
        }
        if (soGiayPhep != null && bacSiRepository.existsBySoGiayPhepAndIdNot(soGiayPhep, idBacSi)) {
            throw new LoiNghiepVu(MaLoi.SO_GIAY_PHEP_DA_TON_TAI);
        }
        if (!hoTen.equals(taiKhoan.getHoTen()) || !Objects.equals(soDienThoai, taiKhoan.getSoDienThoai())) {
            taiKhoanClient.suaThongTin(taiKhoan.getId(), hoTen, soDienThoai);
        }
        try {
            giaoDich.executeWithoutResult(trangThai -> {
                // booking-service khoá cùng dòng này khi xếp ca, nên kiểm tra lại "không còn ca" sau khi giữ khoá
                BacSi dangSua = khoaBacSi(idBacSi);
                if (doiChuyenKhoa) {
                    kiemTraKhongConCaSapToi(idBacSi);
                    dangSua.setChuyenKhoa(entityManager.getReference(ChuyenKhoa.class, idChuyenKhoa));
                }
                dangSua.setSoGiayPhep(soGiayPhep);
                bacSiRepository.flush();
            });
        } catch (DataIntegrityViolationException ex) {
            throw new LoiNghiepVu(MaLoi.XUNG_DOT_DU_LIEU,
                    "loi.XUNG_DOT_DU_LIEU.bacSiVuaThayDoi");
        }
        log.info("Sửa thông tin cơ bản của bác sĩ id={}", idBacSi);
        return hoSoBacSiService.layHoSo(idBacSi);
    }

    @Override
    public AnhHuongNgungCongTacResponse anhHuongNgungCongTac(Long idBacSi) {
        if (!bacSiRepository.existsById(idBacSi)) {
            throw new LoiKhongTimThay("BacSi", idBacSi);
        }
        LocalDateTime bayGio = LocalDateTime.now();
        return new AnhHuongNgungCongTacResponse(
                lichLamViecChiDocRepository.demCaSapToi(idBacSi, bayGio.toLocalDate(), bayGio.toLocalTime()),
                lichHenChiDocRepository.demBiAnhHuongNeuNgungCongTac(idBacSi, bayGio.toLocalDate(),
                        bayGio.toLocalTime()));
    }

    /**
     * Bước 1 là điểm không quay lui: sau khi commit, việc còn lại được làm tiếp bằng cách gọi lại (cả hai bước sau đều
     * gọi lại được), không hoàn tác. Bước 2 và 3 chạy độc lập: một service không phản hồi (DICH_VU_NOI_BO_LOI) thì bước
     * kia vẫn chạy, rồi trả 503 với thông điệp nói việc còn lại. Lỗi nghiệp vụ khác dừng ngay như trước.
     */
    @Override
    public KetQuaNgungCongTacResponse ngungCongTac(Long idTaiKhoanQuanTri, Long idBacSi, String lyDoNhap) {
        String lyDo = lyDoNhap.trim();
        // Bước 1 commit trước: từ đây booking-service không xếp ca mới, không nhận lịch hẹn mới cho bác sĩ này
        Long idTaiKhoan = giaoDich.execute(trangThai -> {
            BacSi bacSi = khoaBacSi(idBacSi);
            bacSi.setTrangThai(TrangThaiBacSi.NGUNG_CONG_TAC);
            return bacSi.getTaiKhoan().getId();
        });
        KetQuaHuyCa ketQua = null;
        try {
            ketQua = lichLamViecClient.huyCaSapToi(idBacSi, idTaiKhoanQuanTri, lyDo);
        } catch (LoiNghiepVu ex) {
            if (ex.getMaLoi() != MaLoi.DICH_VU_NOI_BO_LOI) {
                throw ex;
            }
            log.warn("Bác sĩ id={} đã ngừng công tác nhưng chưa hủy được ca sắp tới (booking-service không phản hồi)",
                    idBacSi);
        }
        boolean daKhoaTaiKhoan = true;
        try {
            taiKhoanClient.voHieuHoa(idTaiKhoan, lyDo);
        } catch (LoiNghiepVu ex) {
            if (ex.getMaLoi() != MaLoi.DICH_VU_NOI_BO_LOI) {
                throw ex;
            }
            daKhoaTaiKhoan = false;
            log.warn("Bác sĩ id={} đã ngừng công tác nhưng chưa khoá được tài khoản id={} (identity-service không"
                    + " phản hồi)", idBacSi, idTaiKhoan);
        }
        if (ketQua == null || !daKhoaTaiKhoan) {
            String bienThe = ketQua == null && !daKhoaTaiKhoan ? "ngungCongTacChuaXong"
                    : ketQua == null ? "ngungCongTacChuaHuyCa" : "ngungCongTacChuaKhoaTaiKhoan";
            throw new LoiNghiepVu(MaLoi.DICH_VU_NOI_BO_LOI, "loi.DICH_VU_NOI_BO_LOI." + bienThe);
        }
        log.info("Bác sĩ id={} ngừng công tác: {} ca bị hủy, {} lịch hẹn cần đổi lịch, tài khoản id={} bị vô hiệu hoá",
                idBacSi, ketQua.soCaDaHuy(), ketQua.soLichHenCanDoi(), idTaiKhoan);
        return new KetQuaNgungCongTacResponse(hoSoBacSiService.layHoSo(idBacSi), ketQua.soCaDaHuy(),
                ketQua.soLichHenCanDoi());
    }

    @Override
    public KetQuaCongTacLaiResponse congTacLai(Long idTaiKhoanQuanTri, Long idBacSi) {
        Long idTaiKhoan = timBacSi(idBacSi).getTaiKhoan().getId();
        // Tài khoản trước: identity-service lỗi thì bác sĩ vẫn ở trạng thái cũ
        taiKhoanClient.kichHoatLai(idTaiKhoan);
        // Commit trước khi khôi phục ca: booking-service chỉ khôi phục ca của bác sĩ đang công tác
        giaoDich.executeWithoutResult(trangThai -> khoaBacSi(idBacSi).setTrangThai(TrangThaiBacSi.DANG_CONG_TAC));
        log.info("Bác sĩ id={} công tác lại, tài khoản id={} được kích hoạt lại", idBacSi, idTaiKhoan);
        KetQuaKhoiPhucCa ketQua;
        try {
            ketQua = lichLamViecClient.khoiPhucCa(idBacSi, idTaiKhoanQuanTri);
        } catch (LoiNghiepVu ex) {
            if (ex.getMaLoi() != MaLoi.DICH_VU_NOI_BO_LOI) {
                throw ex;
            }
            // Bác sĩ vẫn đã công tác lại; booking-service khôi phục các ca này lúc khởi động
            log.warn("Bác sĩ id={} đã công tác lại nhưng chưa khôi phục được ca đã hủy (booking-service không phản hồi)",
                    idBacSi);
            throw new LoiNghiepVu(MaLoi.DICH_VU_NOI_BO_LOI, "loi.DICH_VU_NOI_BO_LOI.congTacLaiChuaKhoiPhucCa");
        }
        return new KetQuaCongTacLaiResponse(hoSoBacSiService.layHoSo(idBacSi), ketQua.soCaKhoiPhuc(),
                ketQua.soCaDoiPhong(), ketQua.soLichHenKhoiPhuc(),
                ketQua.cacCaBoQua() == null ? List.of() : ketQua.cacCaBoQua());
    }

    private void kiemTraKhongConCaSapToi(Long idBacSi) {
        LocalDateTime bayGio = LocalDateTime.now();
        if (lichLamViecChiDocRepository.demCaSapToi(idBacSi, bayGio.toLocalDate(), bayGio.toLocalTime()) > 0) {
            throw new LoiNghiepVu(MaLoi.BAC_SI_CON_CA_LAM_VIEC);
        }
    }

    private BacSi timBacSi(Long idBacSi) {
        return bacSiRepository.timKemTaiKhoanVaChuyenKhoa(idBacSi)
                .orElseThrow(() -> new LoiKhongTimThay("BacSi", idBacSi));
    }

    /** Phải gọi trong transaction. */
    private BacSi khoaBacSi(Long idBacSi) {
        return bacSiRepository.findByIdForUpdate(idBacSi).orElseThrow(() -> new LoiKhongTimThay("BacSi", idBacSi));
    }

}
