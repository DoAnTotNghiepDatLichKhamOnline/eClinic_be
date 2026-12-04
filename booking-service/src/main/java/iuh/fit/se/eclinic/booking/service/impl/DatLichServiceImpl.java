package iuh.fit.se.eclinic.booking.service.impl;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.request.BenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.request.DatLichRequest;
import iuh.fit.se.eclinic.booking.dto.request.NguoiGiamHoRequest;
import iuh.fit.se.eclinic.booking.dto.response.DatLichResponse;
import iuh.fit.se.eclinic.booking.event.DaDatLichChoNguoiThanEvent;
import iuh.fit.se.eclinic.booking.mapper.LichHenMapper;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.KhungGioKhamRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.LichLamViecRepository;
import iuh.fit.se.eclinic.booking.repository.SoDienThoaiHoSoRepository;
import iuh.fit.se.eclinic.booking.service.CauHinhService;
import iuh.fit.se.eclinic.booking.service.DatLichService;
import iuh.fit.se.eclinic.booking.service.LichSuLichHenService;
import iuh.fit.se.eclinic.booking.service.NguoiThucHien;
import iuh.fit.se.eclinic.booking.service.TaiKhoanService;
import iuh.fit.se.eclinic.booking.service.ThongBaoLichHenService;
import iuh.fit.se.eclinic.booking.util.ChuanHoaTen;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.booking.NguoiGiamHo;
import iuh.fit.se.eclinic.common.entity.catalog.BacSi;
import iuh.fit.se.eclinic.common.entity.identity.QuanTriVien;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.entity.scheduling.KhungGioKham;
import iuh.fit.se.eclinic.common.entity.scheduling.LichLamViec;
import iuh.fit.se.eclinic.common.enums.TrangThaiBacSi;
import iuh.fit.se.eclinic.common.enums.KenhDatLich;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.enums.SuKienLichHen;
import iuh.fit.se.eclinic.common.enums.TrangThaiKhungGio;
import iuh.fit.se.eclinic.common.enums.TrangThaiLichHen;
import iuh.fit.se.eclinic.common.enums.TrangThaiLichLamViec;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.enums.TrangThaiTaiKhoan;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.util.ChiaCaLamViec;
import iuh.fit.se.eclinic.common.util.TokenNgauNhien;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class DatLichServiceImpl implements DatLichService {

    private static final int TUOI_THANH_NIEN = 18;

    private static final DateTimeFormatter NGAY_TRONG_MA_TRA_CUU = DateTimeFormatter.BASIC_ISO_DATE;
    private static final int SO_LAN_THU_MA_TRA_CUU = 5;
    private static final String RANG_BUOC_MA_TRA_CUU = "uk_lich_hen_ma_tra_cuu";

    /** Ca đã chọn để đặt cùng các lượt (đã khoá) của khung giờ trong ca đó. */
    private record CaVaLuot(LichLamViec ca, LocalDateTime gioKetThucKhung, List<KhungGioKham> cacLuot) {
    }

    /** Lịch hẹn còn hiệu lực: tính vào trùng giờ và vào giới hạn số lịch mỗi tuần. */
    private static final List<TrangThaiLichHen> TRANG_THAI_CON_HIEU_LUC = List.of(TrangThaiLichHen.DA_XAC_NHAN);

    /** Phần còn lại của tuần (thứ Hai–Chủ nhật) chứa giờ khám: [tu, den), tu không trước bây giờ. */
    record KhoangTuan(LocalDateTime tu, LocalDateTime den) {

        static KhoangTuan cua(LocalDateTime gioBatDauKhung, LocalDateTime bayGio) {
            LocalDateTime dauTuan = gioBatDauKhung.toLocalDate()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .atStartOfDay();
            return new KhoangTuan(dauTuan.isAfter(bayGio) ? dauTuan : bayGio, dauTuan.plusWeeks(1));
        }
    }

    private final LichLamViecRepository lichLamViecRepository;
    private final KhungGioKhamRepository khungGioKhamRepository;
    private final HoSoBenhNhanRepository hoSoBenhNhanRepository;
    private final SoDienThoaiHoSoRepository soDienThoaiHoSoRepository;
    private final LichHenRepository lichHenRepository;
    private final LichHenMapper lichHenMapper;
    private final CauHinhService cauHinhService;
    private final TaiKhoanService taiKhoanService;
    private final ApplicationEventPublisher eventPublisher;
    private final ThongBaoLichHenService thongBaoLichHenService;
    private final LichSuLichHenService lichSuLichHenService;

    /** READ_COMMITTED: request chờ khoá xong phải thấy lịch hẹn request trước vừa commit. */
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DatLichResponse datLich(DatLichRequest request, Long idTaiKhoan) {
        TaiKhoan taiKhoanDat = idTaiKhoan == null ? null : taiKhoanService.layBenhNhanDangHoatDong(idTaiKhoan);
        return dat(request, taiKhoanDat, taiKhoanDat == null ? KenhDatLich.KHACH : KenhDatLich.TAI_KHOAN,
                NguoiThucHien.nguoiDat(taiKhoanDat), NgonNgu.hienTai());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DatLichResponse datQuaHotline(DatLichRequest request, QuanTriVien quanTri, NgonNgu ngonNgu) {
        return dat(request, null, KenhDatLich.HOTLINE, NguoiThucHien.quanTri(quanTri), ngonNgu);
    }

    /** Phần chung của khách / tài khoản đặt và quản trị viên đặt qua tổng đài. */
    private DatLichResponse dat(DatLichRequest request, TaiKhoan taiKhoanDat, KenhDatLich kenhDat,
            NguoiThucHien nguoiDat, NgonNgu ngonNgu) {
        LocalDateTime bayGio = LocalDateTime.now();
        LocalDateTime gioBatDauKhung = request.gioBatDauKhung();
        LocalDate ngayKham = gioBatDauKhung.toLocalDate();
        boolean bacSiBatKy = request.idLichLamViec() == null;
        if (bacSiBatKy == (request.idChuyenKhoa() == null)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE,
                    "loi.DU_LIEU_KHONG_HOP_LE.caHoacChuyenKhoa");
        }
        // Đọc không khoá: ca đích danh, hoặc các ca của chuyên khoa có khung bắt đầu đúng giờ này
        List<LichLamViec> caUngVien = bacSiBatKy
                ? timCaUngVien(request.idChuyenKhoa(), gioBatDauKhung, bayGio.toLocalDate())
                : List.of(timCaDichDanh(request.idLichLamViec(), gioBatDauKhung, bayGio.toLocalDate()));

        BenhNhanRequest benhNhan = request.benhNhan();
        NguoiGiamHoRequest giamHo = nguoiGiamHoCanDung(benhNhan, request.nguoiGiamHo(), ngayKham);
        // Liên hệ ưu tiên SĐT người giám hộ
        String soDienThoaiLienHe = giamHo != null ? giamHo.soDienThoai() : benhNhan.soDienThoai();
        boolean datChoBanThan = taiKhoanDat != null && Boolean.TRUE.equals(request.datChoBanThan());
        // Đọc không khoá, trước khi khoá khung giờ: các từ chối về hồ sơ của tài khoản không giữ khoá nào
        Long idHoSoCuaTaiKhoan = datChoBanThan ? hoSoCuaTaiKhoanKhiDatChoBanThan(taiKhoanDat, benhNhan) : null;
        TaiKhoan chuHoSoMoi = datChoBanThan && idHoSoCuaTaiKhoan == null ? taiKhoanDat : null;

        LocalDateTime moc = bayGio.plus(cauHinhService.hienTai().datTruocToiThieu());
        CaVaLuot daChon = khoaVaChonCa(caUngVien, gioBatDauKhung, moc);
        LichLamViec ca = daChon.ca();
        LocalDateTime gioKetThucKhung = daChon.gioKetThucKhung();
        KhungGioKham luot = chonLuot(daChon.cacLuot(), moc);

        // SĐT tra hồ sơ: SĐT người khám và SĐT liên hệ (của người giám hộ khi có, nên SĐT cha mẹ tìm ra hồ sơ trẻ).
        // Thứ tự khoá luôn là lượt khám -> SĐT (tăng dần) -> hồ sơ: các lần đặt chung SĐT chạy lần lượt, nên không tạo
        // 2 hồ sơ cho 1 người và đếm giới hạn theo SĐT không bị lọt
        SortedSet<String> cacSoDienThoai = new TreeSet<>(List.of(benhNhan.soDienThoai(), soDienThoaiLienHe));
        for (String soDienThoai : cacSoDienThoai) {
            soDienThoaiHoSoRepository.khoaSoDienThoai(soDienThoai, bayGio);
        }
        kiemTraGioiHanTheoSoDienThoai(soDienThoaiLienHe, gioBatDauKhung, bayGio);
        HoSoBenhNhan hoSo = timHoacTaoHoSo(benhNhan, cacSoDienThoai, idHoSoCuaTaiKhoan, chuHoSoMoi, gioBatDauKhung,
                gioKetThucKhung, bayGio);
        // Hồ sơ tìm được đã khớp SĐT, họ tên và ngày sinh: các SĐT vừa dùng vào danh sách SĐT của hồ sơ
        for (String soDienThoai : cacSoDienThoai) {
            soDienThoaiHoSoRepository.ghiNhan(hoSo.getId(), soDienThoai, bayGio);
        }
        NguoiGiamHo nguoiGiamHo = giamHo == null ? null : taoNguoiGiamHo(giamHo);

        luot.setTrangThai(TrangThaiKhungGio.DA_DAT);
        LichHen lichHen = new LichHen();
        lichHen.setHoSoBenhNhan(hoSo);
        lichHen.setNguoiGiamHo(nguoiGiamHo);
        lichHen.setTaiKhoanDat(taiKhoanDat);
        lichHen.setKenhDat(kenhDat);
        lichHen.setBacSi(ca.getBacSi());
        lichHen.setKhungGio(luot);
        lichHen.setPhongKham(ca.getPhongKham());
        lichHen.setSoThuTu(soThuTu(ca, luot));
        lichHen.setLyDoKham(rongThanhNull(request.lyDoKham()));
        lichHen.setSoDienThoaiLienHe(soDienThoaiLienHe);
        lichHen.setEmailLienHe(rongThanhNull(benhNhan.email()));
        lichHen.setCoBaoHiemYTe(Boolean.TRUE.equals(benhNhan.coBaoHiemYTe()));
        lichHen.setNgonNgu(ngonNgu);
        // Bản sao những gì người đặt nhập: hồ sơ đã có không bị sửa, nơi hiển thị cho người đặt dùng bản sao này
        lichHen.setHoTenDaNhap(ChuanHoaTen.gon(benhNhan.hoTen()));
        lichHen.setNgaySinhDaNhap(benhNhan.ngaySinh());
        lichHen.setGioiTinhDaNhap(benhNhan.gioiTinh());
        lichHen.setHoTenGiamHoDaNhap(giamHo == null ? null : ChuanHoaTen.gon(giamHo.hoTen()));
        // Hồ sơ dùng lại luôn khớp SĐT, họ tên và ngày sinh: không còn gì cần đối chiếu (cột giữ cho lịch hẹn cũ)
        lichHen.setCanDoiChieu(false);
        lichHen.setMaTraCuu(taoMaTraCuu(ngayKham));
        lichHen.setMaTokenPhieuKham(TokenNgauNhien.tao());
        luu(lichHen, luot);
        lichSuLichHenService.ghi(lichHen, SuKienLichHen.DAT_LICH, nguoiDat);
        // Chỉ khi đặt mới: đổi lịch do HuyDoiLichServiceImpl báo bác sĩ bằng thông báo "đã đổi"
        thongBaoLichHenService.lichHenMoi(lichHen);
        thongBaoLichHenService.emailDaNhanLich(lichHen);
        // Đặt cho người thân khi đã đăng nhập: sau khi commit, lưu những gì vừa nhập để điền sẵn lần sau
        boolean laHoSoCuaTaiKhoan = taiKhoanDat != null && hoSo.getTaiKhoan() != null
                && hoSo.getTaiKhoan().getId().equals(taiKhoanDat.getId());
        if (taiKhoanDat != null && !datChoBanThan && !laHoSoCuaTaiKhoan
                && !Boolean.FALSE.equals(request.luuNguoiThan())) {
            eventPublisher.publishEvent(
                    new DaDatLichChoNguoiThanEvent(taiKhoanDat.getId(), hoSo.getId(), benhNhan, giamHo));
        }
        return lichHenMapper.toDatLichResponse(lichHen, gioBatDauKhung, gioKetThucKhung, bacSiBatKy);
    }

    private void luu(LichHen lichHen, KhungGioKham luot) {
        try {
            lichHenRepository.saveAndFlush(lichHen);
        } catch (DataIntegrityViolationException ex) {
            if (String.valueOf(ex.getMostSpecificCause().getMessage()).contains(RANG_BUOC_MA_TRA_CUU)) {
                // 2 lịch hẹn cùng lúc sinh trùng mã tra cứu: không phải hết chỗ, để XuLyLoiHandler báo 409 thử lại
                throw ex;
            }
            // Chốt chặn cuối: UNIQUE uk_lich_hen_khung_gio_hieu_luc (lượt còn CON_TRONG nhưng đã có lịch hẹn chiếm chỗ)
            log.warn("Đặt lịch vi phạm ràng buộc DB ở lượt khám {}: {}", luot.getId(),
                    ex.getMostSpecificCause().getMessage());
            throw new LoiNghiepVu(MaLoi.KHUNG_GIO_KHONG_CON_TRONG);
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DatLichResponse datLaiTuLichCu(LichHen cu, Long idLichLamViec, Long idChuyenKhoa,
            LocalDateTime gioBatDauKhung, LocalDateTime bayGio, NgonNgu ngonNgu) {
        boolean bacSiBatKy = idLichLamViec == null;
        if (bacSiBatKy == (idChuyenKhoa == null)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE,
                    "loi.DU_LIEU_KHONG_HOP_LE.caHoacChuyenKhoa");
        }
        List<LichLamViec> caUngVien = bacSiBatKy
                ? timCaUngVien(idChuyenKhoa, gioBatDauKhung, bayGio.toLocalDate())
                : List.of(timCaDichDanh(idLichLamViec, gioBatDauKhung, bayGio.toLocalDate()));
        LocalDateTime moc = bayGio.plus(cauHinhService.hienTai().datTruocToiThieu());
        CaVaLuot daChon = khoaVaChonCa(caUngVien, gioBatDauKhung, moc);
        LichLamViec ca = daChon.ca();
        LocalDateTime gioKetThucKhung = daChon.gioKetThucKhung();
        // Đổi lịch phải sang khung giờ khác: lượt cũ vừa được mở lại nên không chặn thì sẽ "đổi" vào chính chỗ cũ
        KhungGioKham luotCu = cu.getKhungGio();
        if (luotCu.getLichLamViec().getId().equals(ca.getId()) && !luotCu.getGioBatDau().isBefore(gioBatDauKhung)
                && luotCu.getGioBatDau().isBefore(gioKetThucKhung)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.khungGioKhac");
        }
        KhungGioKham luot = chonLuot(daChon.cacLuot(), moc);

        HoSoBenhNhan hoSo = cu.getHoSoBenhNhan();
        if (cu.getSoDienThoaiLienHe() != null) {
            kiemTraGioiHanTheoSoDienThoai(cu.getSoDienThoaiLienHe(), gioBatDauKhung, bayGio);
        }
        kiemTraTrungGioVaGioiHanCuaHoSo(hoSo, gioBatDauKhung, gioKetThucKhung, bayGio);

        luot.setTrangThai(TrangThaiKhungGio.DA_DAT);
        LichHen lichHen = new LichHen();
        lichHen.setLichHenCu(cu);
        lichHen.setHoSoBenhNhan(hoSo);
        lichHen.setNguoiGiamHo(cu.getNguoiGiamHo() == null ? null : new NguoiGiamHo(cu.getNguoiGiamHo()));
        lichHen.setTaiKhoanDat(cu.getTaiKhoanDat());
        lichHen.setKenhDat(cu.getKenhDat());
        lichHen.setBacSi(ca.getBacSi());
        lichHen.setKhungGio(luot);
        lichHen.setPhongKham(ca.getPhongKham());
        lichHen.setSoThuTu(soThuTu(ca, luot));
        lichHen.setLyDoKham(cu.getLyDoKham());
        lichHen.setGhiChu(cu.getGhiChu());
        lichHen.setSoDienThoaiLienHe(cu.getSoDienThoaiLienHe());
        lichHen.setEmailLienHe(cu.getEmailLienHe());
        lichHen.setCoBaoHiemYTe(cu.isCoBaoHiemYTe());
        lichHen.setNgonNgu(ngonNgu);
        lichHen.setHoTenDaNhap(cu.getHoTenDaNhap());
        lichHen.setNgaySinhDaNhap(cu.getNgaySinhDaNhap());
        lichHen.setGioiTinhDaNhap(cu.getGioiTinhDaNhap());
        lichHen.setHoTenGiamHoDaNhap(cu.getHoTenGiamHoDaNhap());
        lichHen.setCanDoiChieu(cu.isCanDoiChieu());
        lichHen.setMaTraCuu(taoMaTraCuu(gioBatDauKhung.toLocalDate()));
        lichHen.setMaTokenPhieuKham(TokenNgauNhien.tao());
        luu(lichHen, luot);
        thongBaoLichHenService.emailDaDoiLich(lichHen);
        return lichHenMapper.toDatLichResponse(lichHen, gioBatDauKhung, gioKetThucKhung, bacSiBatKy);
    }

    /** Ca do người đặt chọn: phải có khung bắt đầu đúng {@code gioBatDauKhung} và còn nhận đặt lịch. */
    private LichLamViec timCaDichDanh(Long idLichLamViec, LocalDateTime gioBatDauKhung, LocalDate homNay) {
        LichLamViec ca = lichLamViecRepository.timTheoIdKemBacSiVaPhongKham(idLichLamViec)
                .orElseThrow(() -> new LoiKhongTimThay("LichLamViec", idLichLamViec));
        gioKetThucKhung(ca, gioBatDauKhung);
        kiemTraCaNhanDatLich(ca, homNay);
        return ca;
    }

    /** "Bác sĩ bất kỳ": các ca của chuyên khoa trong ngày có khung bắt đầu đúng giờ này, theo id tăng dần. */
    private List<LichLamViec> timCaUngVien(Long idChuyenKhoa, LocalDateTime gioBatDauKhung, LocalDate homNay) {
        LocalDate ngay = gioBatDauKhung.toLocalDate();
        if (ngay.isBefore(homNay) || ngay.isAfter(homNay.plusDays(cauHinhService.hienTai().soNgayDatTruocToiDa()))) {
            throw new LoiNghiepVu(MaLoi.KHUNG_GIO_KHONG_KHA_DUNG);
        }
        List<LichLamViec> caUngVien = lichLamViecRepository.timCaDatLichDuoc(ngay, null, idChuyenKhoa).stream()
                .filter(ca -> laGioBatDauKhung(ca, gioBatDauKhung))
                .sorted(Comparator.comparing(LichLamViec::getId))
                .toList();
        if (caUngVien.isEmpty()) {
            throw new LoiNghiepVu(MaLoi.KHUNG_GIO_KHONG_KHA_DUNG);
        }
        return caUngVien;
    }

    /** Khoá lượt của khung giờ ở mọi ca ứng viên rồi chọn ca còn nhiều lượt trống nhất. */
    private CaVaLuot khoaVaChonCa(List<LichLamViec> caUngVien, LocalDateTime gioBatDauKhung, LocalDateTime moc) {
        List<CaVaLuot> daKhoa = new ArrayList<>();
        for (LichLamViec ca : caUngVien) {
            LocalDateTime gioKetThucKhung = gioKetThucKhung(ca, gioBatDauKhung);
            daKhoa.add(new CaVaLuot(ca, gioKetThucKhung,
                    khungGioKhamRepository.khoaCacLuotCuaKhung(ca.getId(), gioBatDauKhung, gioKetThucKhung)));
        }
        CaVaLuot totNhat = null;
        long nhieuNhat = 0;
        CaVaLuot daDu = null;
        for (CaVaLuot ungVien : daKhoa) {
            long conTrong = demLuot(ungVien.cacLuot(), moc, TrangThaiKhungGio.CON_TRONG);
            if (conTrong > nhieuNhat) {
                nhieuNhat = conTrong;
                totNhat = ungVien;
            }
            if (daDu == null && demLuot(ungVien.cacLuot(), moc, TrangThaiKhungGio.DA_DAT) > 0) {
                daDu = ungVien;
            }
        }
        if (totNhat != null) {
            return totNhat;
        }
        return daDu != null ? daDu : daKhoa.get(0);
    }

    /** Số lượt còn kịp đặt (bắt đầu từ {@code moc} trở đi) đang ở trạng thái cho trước. */
    private static long demLuot(List<KhungGioKham> cacLuot, LocalDateTime moc, TrangThaiKhungGio trangThai) {
        return cacLuot.stream()
                .filter(luot -> !luot.getGioBatDau().isBefore(moc) && luot.getTrangThai() == trangThai)
                .count();
    }

    /** true nếu {@code gioBatDauKhung} là giờ bắt đầu 1 khung 1 giờ của ca. */
    private static boolean laGioBatDauKhung(LichLamViec ca, LocalDateTime gioBatDauKhung) {
        LocalTime gio = gioBatDauKhung.toLocalTime();
        return gioBatDauKhung.toLocalDate().equals(ca.getNgayLamViec()) && !gio.isBefore(ca.getGioBatDau())
                && gio.isBefore(ca.getGioKetThuc())
                && ChiaCaLamViec.gioBatDauKhung(ca.getGioBatDau(), gio).equals(gio);
    }

    /** Mã tra cứu ngắn {@code ECL-<ngày khám>-<4 chữ số>}. */
    private String taoMaTraCuu(LocalDate ngayKham) {
        String dau = "ECL-" + ngayKham.format(NGAY_TRONG_MA_TRA_CUU) + "-";
        for (int lan = 0; lan < SO_LAN_THU_MA_TRA_CUU; lan++) {
            String ma = dau + "%04d".formatted(ThreadLocalRandom.current().nextInt(10_000));
            if (!lichHenRepository.existsByMaTraCuu(ma)) {
                return ma;
            }
        }
        return dau + "%06d".formatted(ThreadLocalRandom.current().nextInt(1_000_000));
    }

    /** {@code gioBatDauKhung} phải đúng là giờ bắt đầu 1 khung 1 giờ của ca (khung tính từ giờ bắt đầu ca). */
    private static LocalDateTime gioKetThucKhung(LichLamViec ca, LocalDateTime gioBatDauKhung) {
        if (!laGioBatDauKhung(ca, gioBatDauKhung)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.khungGioNgoaiCa");
        }
        return ca.getNgayLamViec()
                .atTime(ChiaCaLamViec.gioKetThucKhung(gioBatDauKhung.toLocalTime(), ca.getGioKetThuc()));
    }

    /** Điều kiện ca nhận đặt lịch, giống lúc xem khung giờ (LichLamViecRepository#timCaDatLichDuoc). */
    private void kiemTraCaNhanDatLich(LichLamViec ca, LocalDate homNay) {
        BacSi bacSi = ca.getBacSi();
        boolean caDangNhan = ca.getTrangThai() == TrangThaiLichLamViec.HOAT_DONG
                && bacSi.getTrangThai() == TrangThaiBacSi.DANG_CONG_TAC
                && bacSi.getTaiKhoan().getTrangThai() == TrangThaiTaiKhoan.DA_KICH_HOAT;
        LocalDate ngay = ca.getNgayLamViec();
        boolean trongHan = !ngay.isBefore(homNay)
                && !ngay.isAfter(homNay.plusDays(cauHinhService.hienTai().soNgayDatTruocToiDa()));
        if (!caDangNhan || !trongHan) {
            throw new LoiNghiepVu(MaLoi.KHUNG_GIO_KHONG_KHA_DUNG);
        }
    }

    /** Người giám hộ dùng cho lần đặt: chỉ người khám dưới 18 tuổi (tính theo ngày khám) mới cần và phải có. */
    private static NguoiGiamHoRequest nguoiGiamHoCanDung(BenhNhanRequest benhNhan, NguoiGiamHoRequest giamHo,
            LocalDate ngayKham) {
        if (tuoi(benhNhan.ngaySinh(), ngayKham) >= TUOI_THANH_NIEN) {
            return null;
        }
        if (giamHo == null) {
            throw new LoiNghiepVu(MaLoi.THIEU_NGUOI_GIAM_HO);
        }
        if (giamHo.ngaySinh() != null && tuoi(giamHo.ngaySinh(), ngayKham) < TUOI_THANH_NIEN) {
            throw new LoiNghiepVu(MaLoi.NGUOI_GIAM_HO_KHONG_HOP_LE, "loi.NGUOI_GIAM_HO_KHONG_HOP_LE.chuaDuTuoi");
        }
        return giamHo;
    }

    private static int tuoi(LocalDate ngaySinh, LocalDate ngayTinh) {
        return Period.between(ngaySinh, ngayTinh).getYears();
    }

    /** Lượt trống sớm nhất của khung trong các lượt còn kịp đặt (từ {@code moc} trở đi). */
    private static KhungGioKham chonLuot(List<KhungGioKham> cacLuot, LocalDateTime moc) {
        boolean coLuotDaDat = false;
        for (KhungGioKham luot : cacLuot) {
            if (luot.getGioBatDau().isBefore(moc)) {
                continue;
            }
            if (luot.getTrangThai() == TrangThaiKhungGio.CON_TRONG) {
                return luot;
            }
            coLuotDaDat |= luot.getTrangThai() == TrangThaiKhungGio.DA_DAT;
        }
        throw new LoiNghiepVu(coLuotDaDat ? MaLoi.KHUNG_GIO_KHONG_CON_TRONG : MaLoi.KHUNG_GIO_KHONG_KHA_DUNG);
    }

    /**
     * 1 bệnh nhân không giữ 2 lịch cùng khung giờ, và không quá số lịch cho phép trong tuần (thứ Hai–Chủ nhật) của giờ
     * khám.
     */
    private void kiemTraTrungGioVaGioiHanCuaHoSo(HoSoBenhNhan hoSo, LocalDateTime gioBatDauKhung,
            LocalDateTime gioKetThucKhung, LocalDateTime bayGio) {
        if (lichHenRepository.coLichTrongKhoang(hoSo.getId(), TRANG_THAI_CON_HIEU_LUC, gioBatDauKhung,
                gioKetThucKhung)) {
            throw new LoiNghiepVu(MaLoi.LICH_HEN_TRUNG_GIO);
        }
        int toiDa = cauHinhService.hienTai().soLichHieuLucToiDaMoiHoSo();
        KhoangTuan tuan = KhoangTuan.cua(gioBatDauKhung, bayGio);
        if (lichHenRepository.demLichCuaHoSoTrongKhoang(hoSo.getId(), TRANG_THAI_CON_HIEU_LUC, tuan.tu(),
                tuan.den()) >= toiDa) {
            throw new LoiNghiepVu(MaLoi.VUOT_GIOI_HAN_DAT_LICH,
                    "loi.VUOT_GIOI_HAN_DAT_LICH.theoBenhNhan", String.valueOf(toiDa));
        }
    }

    /** 1 SĐT liên hệ không quá số lịch cho phép trong tuần (thứ Hai–Chủ nhật) của giờ khám. */
    private void kiemTraGioiHanTheoSoDienThoai(String soDienThoai, LocalDateTime gioBatDauKhung,
            LocalDateTime bayGio) {
        int toiDa = cauHinhService.hienTai().soLichHieuLucToiDaMoiSoDienThoai();
        KhoangTuan tuan = KhoangTuan.cua(gioBatDauKhung, bayGio);
        if (lichHenRepository.demLichTheoSoDienThoaiTrongKhoang(soDienThoai, TRANG_THAI_CON_HIEU_LUC, tuan.tu(),
                tuan.den()) >= toiDa) {
            throw new LoiNghiepVu(MaLoi.VUOT_GIOI_HAN_DAT_LICH,
                    "loi.VUOT_GIOI_HAN_DAT_LICH.theoSoDienThoai", String.valueOf(toiDa));
        }
    }

    /**
     * Đặt cho bản thân: id hồ sơ đã liên kết của tài khoản, null nếu tài khoản chưa có hồ sơ. Họ tên / ngày sinh nhập vào
     * phải khớp hồ sơ đó; đặt cho người khác thì không chọn "đặt cho bản thân".
     */
    private Long hoSoCuaTaiKhoanKhiDatChoBanThan(TaiKhoan taiKhoan, BenhNhanRequest benhNhan) {
        Optional<HoSoBenhNhan> cuaTaiKhoan = hoSoBenhNhanRepository.findByTaiKhoanId(taiKhoan.getId());
        if (cuaTaiKhoan.isEmpty()) {
            return null;
        }
        HoSoBenhNhan hoSo = cuaTaiKhoan.get();
        if (hoSo.getTrangThaiLienKet() != TrangThaiLienKet.DA_LIEN_KET) {
            throw new LoiNghiepVu(MaLoi.HO_SO_CHO_XAC_MINH);
        }
        if (!khop(hoSo.getHoTen(), hoSo.getNgaySinh(), benhNhan.hoTen(), benhNhan.ngaySinh())) {
            throw new LoiNghiepVu(MaLoi.THONG_TIN_BENH_NHAN_KHONG_KHOP,
                    "loi.THONG_TIN_BENH_NHAN_KHONG_KHOP.datLich");
        }
        return hoSo.getId();
    }

    /**
     * Hồ sơ của lần đặt, khoá dòng. Đặt cho bản thân khi tài khoản đã có hồ sơ: hồ sơ đó. Còn lại: hồ sơ id nhỏ nhất có 1
     * trong các SĐT tra, cùng ngày sinh (hoặc chưa có) và cùng họ tên chuẩn hoá; cùng SĐT mà khác họ tên hoặc ngày sinh là
     * người khác. Không có thì tạo hồ sơ mới (chưa có CCCD, số BHYT), gắn vào tài khoản chỉ khi {@code chuHoSoMoi}.
     * Hồ sơ có sẵn không bao giờ được gắn vào tài khoản ở đây: việc đó qua xác minh.
     */
    private HoSoBenhNhan timHoacTaoHoSo(BenhNhanRequest benhNhan, Collection<String> cacSoDienThoai,
            Long idHoSoCuaTaiKhoan, TaiKhoan chuHoSoMoi, LocalDateTime gioBatDauKhung, LocalDateTime gioKetThucKhung,
            LocalDateTime bayGio) {
        Optional<HoSoBenhNhan> daCo = idHoSoCuaTaiKhoan != null
                ? hoSoBenhNhanRepository.findByIdForUpdate(idHoSoCuaTaiKhoan)
                : hoSoBenhNhanRepository.timTheoSoDienThoaiVaNgaySinhForUpdate(cacSoDienThoai, benhNhan.ngaySinh())
                        .stream()
                        .filter(hoSo -> ChuanHoaTen.giongNhau(hoSo.getHoTen(), benhNhan.hoTen()))
                        .findFirst();
        if (daCo.isEmpty()) {
            HoSoBenhNhan hoSo = new HoSoBenhNhan();
            hoSo.setDiaChi(rongThanhNull(benhNhan.diaChi()));
            hoSo.setHoTen(ChuanHoaTen.gon(benhNhan.hoTen()));
            hoSo.setNgaySinh(benhNhan.ngaySinh());
            hoSo.setGioiTinh(benhNhan.gioiTinh());
            hoSo.setSoDienThoai(benhNhan.soDienThoai());
            if (chuHoSoMoi != null) {
                hoSo.setTaiKhoan(chuHoSoMoi);
                hoSo.setTrangThaiLienKet(TrangThaiLienKet.DA_LIEN_KET);
            }
            // 2 lần đặt cùng lúc tạo hồ sơ cho cùng 1 tài khoản: lần sau vi phạm UNIQUE id_tai_khoan -> 409
            return hoSoBenhNhanRepository.saveAndFlush(hoSo);
        }
        HoSoBenhNhan hoSo = daCo.get();
        kiemTraTrungGioVaGioiHanCuaHoSo(hoSo, gioBatDauKhung, gioKetThucKhung, bayGio);
        if (hoSo.getNgaySinh() == null) {
            hoSo.setNgaySinh(benhNhan.ngaySinh());
        }
        if (hoSo.getGioiTinh() == null) {
            hoSo.setGioiTinh(benhNhan.gioiTinh());
        }
        if (hoSo.getDiaChi() == null) {
            hoSo.setDiaChi(rongThanhNull(benhNhan.diaChi()));
        }
        return hoSo;
    }

    /** Người giám hộ đúng như người đặt nhập cho lần đặt này (không có CCCD). */
    private static NguoiGiamHo taoNguoiGiamHo(NguoiGiamHoRequest giamHo) {
        NguoiGiamHo nguoiGiamHo = new NguoiGiamHo();
        nguoiGiamHo.setHoTen(ChuanHoaTen.gon(giamHo.hoTen()));
        nguoiGiamHo.setQuanHe(giamHo.quanHe());
        nguoiGiamHo.setSoDienThoai(giamHo.soDienThoai());
        nguoiGiamHo.setNgaySinh(giamHo.ngaySinh());
        return nguoiGiamHo;
    }

    /** Họ tên giống nhau (không xét dấu, hoa thường) và ngày sinh trùng hoặc đang trống. */
    private static boolean khop(String hoTenDaLuu, LocalDate ngaySinhDaLuu, String hoTen, LocalDate ngaySinh) {
        return ChuanHoaTen.giongNhau(hoTenDaLuu, hoTen)
                && (ngaySinhDaLuu == null || ngaySinh == null || ngaySinhDaLuu.equals(ngaySinh));
    }

    /** Số thứ tự = thứ hạng của lượt khám trong các lượt của phòng trong ngày, theo giờ khám. */
    private int soThuTu(LichLamViec ca, KhungGioKham luot) {
        return (int) khungGioKhamRepository.demLuotDungTruoc(ca.getPhongKham().getId(), ca.getNgayLamViec(),
                luot.getGioBatDau(), luot.getId()) + 1;
    }

    private static String rongThanhNull(String chuoi) {
        return chuoi == null || chuoi.isBlank() ? null : chuoi.trim();
    }

}
