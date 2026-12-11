package iuh.fit.se.eclinic.medical.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import iuh.fit.se.eclinic.common.config.BenhAnProperties;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.catalog.BacSi;
import iuh.fit.se.eclinic.common.entity.medical.BanNhapKham;
import iuh.fit.se.eclinic.common.entity.medical.ChiTietDonThuoc;
import iuh.fit.se.eclinic.common.entity.medical.HoSoBenhAn;
import iuh.fit.se.eclinic.common.entity.medical.Icd10;
import iuh.fit.se.eclinic.common.entity.medical.Thuoc;
import iuh.fit.se.eclinic.common.enums.TrangThaiGopHoSo;
import iuh.fit.se.eclinic.common.enums.TrangThaiLichHen;
import iuh.fit.se.eclinic.common.enums.TruongBenhAn;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.util.DinhDanhKhiKham;
import iuh.fit.se.eclinic.common.util.MaLuotKham;
import iuh.fit.se.eclinic.common.util.TokenNgauNhien;
import iuh.fit.se.eclinic.medical.dto.request.BanNhapKhamRequest;
import iuh.fit.se.eclinic.medical.dto.request.BenhAnRequest;
import iuh.fit.se.eclinic.medical.dto.request.DonThuocRequest;
import iuh.fit.se.eclinic.medical.dto.request.SinhHieuRequest;
import iuh.fit.se.eclinic.medical.dto.response.BanNhapKhamResponse;
import iuh.fit.se.eclinic.medical.dto.response.BenhAnResponse;
import iuh.fit.se.eclinic.medical.dto.response.NoiDungBenhAn;
import iuh.fit.se.eclinic.medical.mapper.BenhAnMapper;
import iuh.fit.se.eclinic.medical.repository.BanNhapKhamRepository;
import iuh.fit.se.eclinic.medical.repository.HoSoBenhAnRepository;
import iuh.fit.se.eclinic.medical.repository.LichHenKhamRepository;
import iuh.fit.se.eclinic.medical.service.BacSiDangNhapService;
import iuh.fit.se.eclinic.medical.service.Icd10Service;
import iuh.fit.se.eclinic.medical.service.KhamBenhService;
import iuh.fit.se.eclinic.medical.service.LichSuSuaBenhAnService;
import iuh.fit.se.eclinic.medical.service.ThuocService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class KhamBenhServiceImpl implements KhamBenhService {

    /** Số ngày dùng tối đa của 1 thuốc; {@link #SO_NGAY_DUNG_MAN_TINH} khi chẩn đoán chính mạn tính (TT 26/2025). */
    private static final int SO_NGAY_DUNG_TOI_DA = 30;
    private static final int SO_NGAY_DUNG_MAN_TINH = 90;
    /** Trẻ dưới số tháng tuổi này có kê thuốc thì phải ghi cân nặng (TT 26/2025). */
    private static final int SO_THANG_TUOI_PHAI_CO_CAN_NANG = 72;
    private static final SinhHieuRequest SINH_HIEU_TRONG = new SinhHieuRequest(null, null, null, null, null, null, null);
    /** Số ký tự tối đa của JSON bản nháp (cột MEDIUMTEXT; TEXT 64 KB không đủ cho tiếng Việt utf8mb4). */
    private static final int DO_DAI_BAN_NHAP_TOI_DA = 200_000;

    private final BacSiDangNhapService bacSiDangNhapService;
    private final LichHenKhamRepository lichHenKhamRepository;
    private final HoSoBenhAnRepository hoSoBenhAnRepository;
    private final ThuocService thuocService;
    private final Icd10Service icd10Service;
    private final LichSuSuaBenhAnService lichSuSuaBenhAnService;
    private final BenhAnMapper benhAnMapper;
    private final BenhAnProperties benhAnProperties;
    private final BanNhapKhamRepository banNhapKhamRepository;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional
    public BenhAnResponse ghiNhan(Long idTaiKhoanBacSi, Long idLichHen, BenhAnRequest request) {
        BacSi bacSi = bacSiDangNhapService.layBacSiDangHoatDong(idTaiKhoanBacSi);
        // Khoá dòng lịch hẹn rồi mới kiểm tra: bấm lưu 2 lần thì lần sau thấy lịch hẹn đã hoàn thành
        LichHen lichHen = cuaBacSi(bacSi, lichHenKhamRepository.findByIdForUpdate(idLichHen));
        if (!lichHen.getTrangThai().choPhepChuyenSang(TrangThaiLichHen.DA_HOAN_THANH)) {
            throw new LoiNghiepVu(MaLoi.LICH_HEN_KHONG_KHAM_DUOC);
        }
        // Ca khám đã hủy, lịch hẹn chờ bệnh nhân đổi lịch: không khám được (hàng đợi cũng không gọi lịch hẹn này)
        if (lichHen.isCanDoiLich()) {
            throw new LoiNghiepVu(MaLoi.LICH_HEN_KHONG_KHAM_DUOC);
        }
        if (lichHen.getKhungGio().getGioBatDau().toLocalDate().isAfter(LocalDate.now())) {
            throw new LoiNghiepVu(MaLoi.CHUA_DEN_NGAY_KHAM);
        }
        // Đặt lịch không nhận CCCD / số BHYT: bác sĩ phải ghi đủ giấy tờ (DinhDanhKhiKham) rồi mới hoàn thành khám
        List<DinhDanhKhiKham.Thieu> thieu = DinhDanhKhiKham.conThieu(lichHen, lichHenKhamRepository
                .coYeuCauGop(lichHen.getHoSoBenhNhan().getId(), TrangThaiGopHoSo.CHO_DUYET));
        if (!thieu.isEmpty()) {
            throw new LoiNghiepVu(MaLoi.THIEU_DINH_DANH_BENH_NHAN,
                    "loi.THIEU_DINH_DANH_BENH_NHAN." + thieu.get(0).bienThe());
        }
        HoSoBenhAn benhAn = new HoSoBenhAn();
        benhAn.setLichHen(lichHen);
        benhAn.setHoSoBenhNhan(lichHen.getHoSoBenhNhan());
        benhAn.setBacSi(bacSi);
        benhAn.setMaTokenSoKham(TokenNgauNhien.tao());
        ganNoiDung(benhAn, request);
        hoSoBenhAnRepository.saveAndFlush(benhAn);
        // Bản nháp đã thành kết quả khám: xoá cùng transaction (lưu tạm đến sau bị chặn vì lệch phiên bản)
        banNhapKhamRepository.xoaTheoLichHen(idLichHen);
        // Ngoại lệ có chủ đích: chỉ đổi trạng thái lịch hẹn và gán mã lượt khám, cùng transaction với hồ sơ bệnh án.
        // Mã suy từ id lịch hẹn (dòng đang khoá) nên nhiều lượt hoàn thành cùng lúc không trùng mã
        lichHen.setMaLuotKham(MaLuotKham.tu(lichHen.getId(), lichHen.getKhungGio().getGioBatDau().toLocalDate()));
        lichHen.chuyenTrangThai(TrangThaiLichHen.DA_HOAN_THANH);
        log.info("Bác sĩ id={} ghi nhận kết quả khám cho lịch hẹn id={}", bacSi.getId(), idLichHen);
        return benhAnMapper.toResponse(benhAn, lichHen);
    }

    @Override
    @Transactional
    public BenhAnResponse sua(Long idTaiKhoanBacSi, Long idLichHen, BenhAnRequest request) {
        BacSi bacSi = bacSiDangNhapService.layBacSiDangHoatDong(idTaiKhoanBacSi);
        // Khoá dòng lịch hẹn: 2 lần sửa cùng lúc chạy lần lượt, lần sau thấy phiên bản đã tăng
        LichHen lichHen = cuaBacSi(bacSi, lichHenKhamRepository.findByIdForUpdate(idLichHen));
        HoSoBenhAn benhAn = layBenhAn(idLichHen);
        if (LocalDateTime.now().isAfter(benhAnProperties.hanSua(benhAn.getNgayTao()))) {
            throw new LoiNghiepVu(MaLoi.HET_HAN_SUA_BENH_AN);
        }
        if (request.phienBan() != benhAn.getPhienBan()) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_DA_THAY_DOI);
        }
        NoiDungBenhAn truoc = NoiDungBenhAn.tu(benhAn);
        ganNoiDung(benhAn, request);
        NoiDungBenhAn sau = NoiDungBenhAn.tu(benhAn);
        List<TruongBenhAn> cacTruongDoi = NoiDungBenhAn.cacTruongDoi(truoc, sau);
        if (cacTruongDoi.isEmpty()) {
            // Ném trong transaction: đơn thuốc vừa thay trong bộ nhớ bị rollback, không ghi gì
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.benhAnKhongDoi");
        }
        benhAn.setPhienBan(benhAn.getPhienBan() + 1);
        benhAn.setNgaySuaCuoi(LocalDateTime.now());
        hoSoBenhAnRepository.saveAndFlush(benhAn);
        banNhapKhamRepository.xoaTheoLichHen(idLichHen);
        lichSuSuaBenhAnService.ghi(benhAn, bacSi, request.lyDoSua().trim(), truoc, sau);
        log.info("Bác sĩ id={} sửa hồ sơ bệnh án của lịch hẹn id={} lên phiên bản {}, đổi {}", bacSi.getId(), idLichHen,
                benhAn.getPhienBan(), cacTruongDoi);
        return benhAnMapper.toResponse(benhAn, lichHen);
    }

    @Override
    public BenhAnResponse xem(Long idTaiKhoanBacSi, Long idLichHen) {
        BacSi bacSi = bacSiDangNhapService.layBacSiDangHoatDong(idTaiKhoanBacSi);
        LichHen lichHen = cuaBacSi(bacSi, lichHenKhamRepository.findById(idLichHen));
        return benhAnMapper.toResponse(layBenhAn(idLichHen), lichHen);
    }

    @Override
    public BanNhapKhamResponse xemBanNhap(Long idTaiKhoanBacSi, Long idLichHen) {
        BacSi bacSi = bacSiDangNhapService.layBacSiDangHoatDong(idTaiKhoanBacSi);
        cuaBacSi(bacSi, lichHenKhamRepository.findById(idLichHen));
        // Bản nháp do bác sĩ khác lưu (lịch hẹn đã đổi bác sĩ) không cho bác sĩ này thấy
        return banNhapKhamRepository.findByLichHenId(idLichHen)
                .filter(banNhap -> banNhap.getBacSi().getId().equals(bacSi.getId()))
                .map(banNhap -> new BanNhapKhamResponse(banNhap.getPhienBanNen(),
                        jsonMapper.readTree(banNhap.getDuLieu()), banNhap.getNgayCapNhat()))
                .orElse(null);
    }

    @Override
    @Transactional
    public BanNhapKhamResponse luuBanNhap(Long idTaiKhoanBacSi, Long idLichHen, BanNhapKhamRequest request) {
        BacSi bacSi = bacSiDangNhapService.layBacSiDangHoatDong(idTaiKhoanBacSi);
        // Khoá dòng lịch hẹn như ghiNhan: lưu tạm và hoàn thành khám chạy lần lượt, lưu tạm đến sau thấy hồ sơ bệnh án
        LichHen lichHen = cuaBacSi(bacSi, lichHenKhamRepository.findByIdForUpdate(idLichHen));
        JsonNode duLieu = request.duLieu();
        if (duLieu == null || !duLieu.isObject() || duLieu.toString().length() > DO_DAI_BAN_NHAP_TOI_DA) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.banNhap");
        }
        Optional<HoSoBenhAn> benhAn = hoSoBenhAnRepository.findByLichHenId(idLichHen);
        if (benhAn.isPresent()) {
            // Đang sửa hồ sơ bệnh án: cùng hạn sửa với sua, và phải dựa trên phiên bản đang lưu
            if (LocalDateTime.now().isAfter(benhAnProperties.hanSua(benhAn.get().getNgayTao()))) {
                throw new LoiNghiepVu(MaLoi.HET_HAN_SUA_BENH_AN);
            }
            if (!Objects.equals(request.phienBanNen(), benhAn.get().getPhienBan())) {
                throw new LoiNghiepVu(MaLoi.DU_LIEU_DA_THAY_DOI, "loi.DU_LIEU_DA_THAY_DOI.banNhap");
            }
        } else {
            // Chưa có hồ sơ bệnh án: bản nháp phải dựa trên form ghi nhận (phienBanNen null)
            if (request.phienBanNen() != null) {
                throw new LoiNghiepVu(MaLoi.DU_LIEU_DA_THAY_DOI, "loi.DU_LIEU_DA_THAY_DOI.banNhap");
            }
            // Cùng điều kiện với ghiNhan; chưa đến ngày khám vẫn lưu tạm được (form mở được trước ngày)
            if (!lichHen.getTrangThai().choPhepChuyenSang(TrangThaiLichHen.DA_HOAN_THANH) || lichHen.isCanDoiLich()) {
                throw new LoiNghiepVu(MaLoi.LICH_HEN_KHONG_KHAM_DUOC);
            }
        }
        BanNhapKham banNhap = banNhapKhamRepository.findByLichHenId(idLichHen).orElseGet(BanNhapKham::new);
        if (banNhap.getLichHen() == null) {
            banNhap.setLichHen(lichHen);
        }
        banNhap.setBacSi(bacSi);
        banNhap.setPhienBanNen(request.phienBanNen());
        banNhap.setDuLieu(duLieu.toString());
        banNhap.setNgayCapNhat(LocalDateTime.now());
        banNhapKhamRepository.saveAndFlush(banNhap);
        return new BanNhapKhamResponse(banNhap.getPhienBanNen(), duLieu, banNhap.getNgayCapNhat());
    }

    @Override
    @Transactional
    public void xoaBanNhap(Long idTaiKhoanBacSi, Long idLichHen) {
        BacSi bacSi = bacSiDangNhapService.layBacSiDangHoatDong(idTaiKhoanBacSi);
        cuaBacSi(bacSi, lichHenKhamRepository.findById(idLichHen));
        banNhapKhamRepository.xoaTheoLichHen(idLichHen);
    }

    /** Lịch hẹn không có và lịch hẹn của bác sĩ khác trả cùng 1 lỗi: không lộ lịch hẹn nào tồn tại. */
    private static LichHen cuaBacSi(BacSi bacSi, Optional<LichHen> lichHen) {
        return lichHen
                .filter(timThay -> timThay.getBacSi().getId().equals(bacSi.getId()))
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.lichHen"));
    }

    private HoSoBenhAn layBenhAn(Long idLichHen) {
        return hoSoBenhAnRepository.timTheoLichHenKemDonThuoc(idLichHen)
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.benhAn"));
    }

    /** Ghi kết quả khám và thay toàn bộ đơn thuốc bằng các dòng trong request. */
    private void ganNoiDung(HoSoBenhAn benhAn, BenhAnRequest request) {
        // Kiểm tra hết trước khi đụng tới hồ sơ bệnh án: dữ liệu không hợp lệ thì không đổi gì
        List<DonThuocRequest> cacDong = request.donThuoc() == null ? List.of() : request.donThuoc();
        // Thuốc đơn này đã có từ trước vẫn giữ được dù đã ngừng dùng / chưa xác minh; chỉ dòng thêm mới bị từ chối
        Set<Long> idThuocDaCo = benhAn.getChiTietDonThuoc().stream()
                .map(chiTiet -> chiTiet.getThuoc().getId())
                .collect(Collectors.toSet());
        List<Long> idCacThuoc = cacDong.stream().map(DonThuocRequest::idThuoc).toList();
        Map<Long, Thuoc> thuocTheoId = thuocService.layDeKe(idCacThuoc, idThuocDaCo);
        Set<Long> daGap = new HashSet<>();
        for (Long idThuoc : idCacThuoc) {
            if (!daGap.add(idThuoc)) {
                throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.thuocTrungLap",
                        thuocTheoId.get(idThuoc).getTenThuoc());
            }
        }
        Icd10 icdChinh = StringUtils.hasText(request.maIcdChinh()) ? icd10Service.layDeGhi(request.maIcdChinh()) : null;
        // Thông tư 26/2025/TT-BYT điều 6.8: mỗi thuốc tối đa 30 ngày, 90 ngày với bệnh thuộc Phụ lục VII
        int soNgayToiDa = icdChinh != null && icdChinh.isManTinh() ? SO_NGAY_DUNG_MAN_TINH : SO_NGAY_DUNG_TOI_DA;
        for (DonThuocRequest dong : cacDong) {
            if (dong.soNgayDung() > soNgayToiDa) {
                throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.soNgayDungToiDa",
                        thuocTheoId.get(dong.idThuoc()).getTenThuoc(), soNgayToiDa);
            }
        }
        SinhHieuRequest sinhHieu = request.sinhHieu() == null ? SINH_HIEU_TRONG : request.sinhHieu();
        Integer tamThu = sinhHieu.huyetApTamThu();
        Integer tamTruong = sinhHieu.huyetApTamTruong();
        if ((tamThu == null) != (tamTruong == null) || (tamThu != null && tamTruong >= tamThu)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.huyetAp");
        }
        // Thông tư 26/2025/TT-BYT điều 6: đơn thuốc của trẻ dưới 72 tháng ghi cân nặng
        if (!cacDong.isEmpty() && sinhHieu.canNang() == null && duoi72Thang(benhAn)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.canNangTreEm");
        }
        LocalDate ngayTaiKham = request.ngayTaiKhamDeXuat();
        // Sửa mà giữ nguyên ngày tái khám cũ thì được dù ngày đó đã qua; ngày mới phải sau hôm nay
        if (ngayTaiKham != null && !ngayTaiKham.isAfter(LocalDate.now())
                && !ngayTaiKham.equals(benhAn.getNgayTaiKhamDeXuat())) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.ngayTaiKham");
        }
        benhAn.setLyDoKham(rongThanhNull(request.lyDoKham()));
        benhAn.setMach(sinhHieu.mach());
        // Đưa số thập phân về đúng số chữ số của cột để 37.50 và 37.5 là 1 giá trị
        benhAn.setNhietDo(theoCot(sinhHieu.nhietDo(), 1));
        benhAn.setHuyetApTamThu(tamThu);
        benhAn.setHuyetApTamTruong(tamTruong);
        benhAn.setNhipTho(sinhHieu.nhipTho());
        benhAn.setCanNang(theoCot(sinhHieu.canNang(), 2));
        benhAn.setChieuCao(theoCot(sinhHieu.chieuCao(), 1));
        benhAn.setKhamLamSang(rongThanhNull(request.khamLamSang()));
        benhAn.setChanDoan(request.chanDoan().trim());
        benhAn.setIcdChinh(icdChinh);
        benhAn.setChanDoanKemTheo(rongThanhNull(request.chanDoanKemTheo()));
        benhAn.setGhiChu(rongThanhNull(request.ghiChu()));
        benhAn.setNgayTaiKhamDeXuat(request.ngayTaiKhamDeXuat());
        new ArrayList<>(benhAn.getChiTietDonThuoc()).forEach(benhAn::removeChiTietDonThuoc);
        for (DonThuocRequest dong : cacDong) {
            ChiTietDonThuoc chiTiet = new ChiTietDonThuoc();
            chiTiet.setThuoc(thuocTheoId.get(dong.idThuoc()));
            chiTiet.setLieuDung(rongThanhNull(dong.lieuDung()));
            chiTiet.setSoLanMoiNgay(dong.soLanMoiNgay());
            chiTiet.setSoNgayDung(dong.soNgayDung());
            chiTiet.setSoLuong(dong.soLuong());
            chiTiet.setGhiChuSuDung(rongThanhNull(dong.ghiChuSuDung()));
            benhAn.addChiTietDonThuoc(chiTiet);
        }
    }

    /** Bệnh nhân dưới 72 tháng tuổi vào ngày khám (không phải hôm nay: hồ sơ ghi được sau ngày khám). */
    private static boolean duoi72Thang(HoSoBenhAn benhAn) {
        LocalDate ngaySinh = benhAn.getHoSoBenhNhan().getNgaySinh();
        LocalDate ngayKham = benhAn.getLichHen().getKhungGio().getGioBatDau().toLocalDate();
        return ngaySinh != null && ngayKham.isBefore(ngaySinh.plusMonths(SO_THANG_TUOI_PHAI_CO_CAN_NANG));
    }

    private static BigDecimal theoCot(BigDecimal so, int soChuSoThapPhan) {
        return so == null ? null : so.setScale(soChuSoThapPhan, RoundingMode.HALF_UP);
    }

    private static String rongThanhNull(String chuoi) {
        return chuoi == null || chuoi.isBlank() ? null : chuoi.trim();
    }

}
