package iuh.fit.se.eclinic.booking.service.impl;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.request.LocLichHen;
import iuh.fit.se.eclinic.booking.dto.request.PhamViLichHen;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaCuaToiResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichHenChiTietCuaToiResponse;
import iuh.fit.se.eclinic.booking.dto.response.KetQuaKhamResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichHenCuaToiResponse;
import iuh.fit.se.eclinic.booking.dto.response.NguoiDatLich;
import iuh.fit.se.eclinic.booking.mapper.DanhGiaMapper;
import iuh.fit.se.eclinic.booking.mapper.LichHenMapper;
import iuh.fit.se.eclinic.booking.mapper.KetQuaKhamMapper;
import iuh.fit.se.eclinic.booking.repository.DanhGiaRepository;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhAnChiDocRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.service.HoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.HoSoNguoiBenhService;
import iuh.fit.se.eclinic.booking.service.LichHenService;
import iuh.fit.se.eclinic.booking.service.TaiKhoanService;
import iuh.fit.se.eclinic.booking.util.KhoangNgay;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.medical.HoSoBenhAn;
import iuh.fit.se.eclinic.common.enums.TrangThaiLichHen;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.util.MaLuotKham;
import iuh.fit.se.eclinic.common.util.MaNguoiBenh;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LichHenServiceImpl implements LichHenService {

    /** Lịch hẹn còn phải khám: cùng lượt khám chưa kết thúc thì là lịch "sắp tới". */
    private static final List<TrangThaiLichHen> TRANG_THAI_CON_HIEU_LUC = List.of(TrangThaiLichHen.DA_XAC_NHAN);

    /** 4 chữ số (hoặc 6 khi ngày quá đông); lịch hẹn có trước khi có mã dùng id nên có thể dài hơn. */
    private static final Pattern DANG_MA_TRA_CUU = Pattern.compile("(?i)ECL-\\d{8}-\\d{4,7}");
    /** Dạng của TokenNgauNhien.tao(), như PhieuKhamServiceImpl. */
    private static final Pattern DANG_MA_PHIEU_KHAM = Pattern.compile("[A-Za-z0-9_-]{43}");
    /** Số lịch DA_XAC_NHAN từ hôm nay của 1 hồ sơ xét khi tra bằng mã người bệnh (hôm nay đứng đầu danh sách). */
    private static final int SO_LICH_TOI_DA_KHI_CHON = 100;

    private final LichHenRepository lichHenRepository;
    private final HoSoBenhNhanService hoSoBenhNhanService;
    private final HoSoBenhAnChiDocRepository hoSoBenhAnChiDocRepository;
    private final KetQuaKhamMapper ketQuaKhamMapper;
    private final TaiKhoanService taiKhoanService;
    private final LichHenMapper lichHenMapper;
    private final DanhGiaRepository danhGiaRepository;
    private final DanhGiaMapper danhGiaMapper;
    private final HoSoNguoiBenhService hoSoNguoiBenhService;

    @Override
    public LichHen layTheoId(Long id) {
        return lichHenRepository.findById(id).orElseThrow(() -> new LoiKhongTimThay("LichHen", id));
    }

    @Override
    public List<LichHen> timTheoHoSoBenhNhan(Long hoSoBenhNhanId) {
        return lichHenRepository.findByHoSoBenhNhanIdOrderByNgayTaoDesc(hoSoBenhNhanId);
    }

    @Override
    public List<LichHen> timTheoBacSiVaTrangThai(Long bacSiId, TrangThaiLichHen trangThai) {
        return lichHenRepository.findByBacSiIdAndTrangThaiOrderByNgayTaoDesc(bacSiId, trangThai);
    }

    @Override
    public TrangDuLieu<LichHenCuaToiResponse> lichHenCuaToi(Long idTaiKhoan, LocLichHen loc, PhamViLichHen phamVi,
            int trang, int kichThuoc) {
        taiKhoanService.layBenhNhanDangHoatDong(idTaiKhoan);
        Pageable phanTrang = PageRequest.of(trang, kichThuoc);
        LocalDateTime bayGio = LocalDateTime.now();
        HoSoBenhNhan hoSoCuaToi = hoSoDaLienKet(idTaiKhoan);
        Long idHoSoCuaToi = hoSoCuaToi == null ? null : hoSoCuaToi.getId();
        String cccdCuaToi = hoSoCuaToi == null ? null : hoSoCuaToi.getCccd();
        boolean chiBanThan = phamVi == PhamViLichHen.BAN_THAN;
        boolean chiNguoiKhac = phamVi == PhamViLichHen.NGUOI_KHAC;
        Page<LichHen> lichHen = switch (loc) {
            case TAT_CA -> lichHenRepository.timCuaTaiKhoan(idTaiKhoan, idHoSoCuaToi, cccdCuaToi, chiBanThan,
                    chiNguoiKhac, phanTrang);
            case SAP_TOI -> lichHenRepository.timSapToiCuaTaiKhoan(idTaiKhoan, idHoSoCuaToi, cccdCuaToi, chiBanThan,
                    chiNguoiKhac, TRANG_THAI_CON_HIEU_LUC, bayGio, phanTrang);
            case LICH_SU -> lichHenRepository.timLichSuCuaTaiKhoan(idTaiKhoan, idHoSoCuaToi, cccdCuaToi, chiBanThan,
                    chiNguoiKhac, TRANG_THAI_CON_HIEU_LUC, bayGio, phanTrang);
        };
        return TrangDuLieu.tu(lichHen.map(l -> lichHenMapper.toLichHenCuaToi(l, idHoSoCuaToi, idTaiKhoan)));
    }

    @Override
    public List<LichHenCuaToiResponse> lichCuaToiTrongKhoang(Long idTaiKhoan, LocalDate tuNgay, LocalDate denNgay,
            PhamViLichHen phamVi) {
        KhoangNgay.kiemTra(tuNgay, denNgay);
        taiKhoanService.layBenhNhanDangHoatDong(idTaiKhoan);
        HoSoBenhNhan hoSoCuaToi = hoSoDaLienKet(idTaiKhoan);
        Long idHoSoCuaToi = hoSoCuaToi == null ? null : hoSoCuaToi.getId();
        return lichHenRepository
                .timCuaTaiKhoanTrongKhoang(idTaiKhoan, idHoSoCuaToi, hoSoCuaToi == null ? null : hoSoCuaToi.getCccd(),
                        phamVi == PhamViLichHen.BAN_THAN, phamVi == PhamViLichHen.NGUOI_KHAC, tuNgay.atStartOfDay(),
                        denNgay.plusDays(1).atStartOfDay())
                .stream()
                .map(lichHen -> lichHenMapper.toLichHenCuaToi(lichHen, idHoSoCuaToi, idTaiKhoan))
                .toList();
    }

    @Override
    public LichHenChiTietCuaToiResponse chiTietCuaToi(Long idTaiKhoan, String maPhieuKham) {
        taiKhoanService.layBenhNhanDangHoatDong(idTaiKhoan);
        HoSoBenhNhan hoSoCuaToi = hoSoDaLienKet(idTaiKhoan);
        Long idHoSoCuaToi = hoSoCuaToi == null ? null : hoSoCuaToi.getId();
        LichHen lichHen = lichHenRepository
                .timCuaTaiKhoanTheoMaPhieuKham(idTaiKhoan, idHoSoCuaToi,
                        hoSoCuaToi == null ? null : hoSoCuaToi.getCccd(), maPhieuKham)
                // Cột mã không phân biệt hoa thường: so lại chính xác
                .filter(l -> l.getMaTokenPhieuKham().equals(maPhieuKham))
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.lichHen"));
        LichHenCuaToiResponse dong = lichHenMapper.toLichHenCuaToi(lichHen, idHoSoCuaToi, idTaiKhoan);
        // Kết quả khám chỉ cho người khám là chủ tài khoản, hoặc lịch do chính tài khoản này đặt
        boolean duocXemKetQua = lichHen.getTrangThai() == TrangThaiLichHen.DA_HOAN_THANH
                && (dong.laBanThan() || dong.nguoiDat() == NguoiDatLich.TOI);
        KetQuaKhamResponse ketQua = !duocXemKetQua ? null
                : hoSoBenhAnChiDocRepository.timTheoLichHenKemDonThuoc(List.of(lichHen.getId())).stream()
                        .findFirst().map(ketQuaKhamMapper::toResponse).orElse(null);
        // Người được đánh giá = người được xem kết quả khám
        DanhGiaCuaToiResponse danhGia = !duocXemKetQua ? null
                : danhGiaRepository.findByLichHenId(lichHen.getId()).map(danhGiaMapper::toCuaToi).orElse(null);
        return lichHenMapper.toChiTietCuaToi(lichHen, dong, ketQua, duocXemKetQua && danhGia == null, danhGia);
    }

    private HoSoBenhNhan hoSoDaLienKet(Long idTaiKhoan) {
        return hoSoBenhNhanService.timDaLienKetCuaTaiKhoan(idTaiKhoan).orElse(null);
    }

    @Override
    public Optional<LichHen> timTheoMa(String ma, Long idBacSi) {
        String maGon = boDuongDan(ma == null ? "" : ma.trim());
        if (DANG_MA_TRA_CUU.matcher(maGon).matches()) {
            return lichHenRepository.timTheoMaTraCuu(maGon.toUpperCase(Locale.ROOT));
        }
        if (MaLuotKham.DANG.matcher(maGon).matches()) {
            return lichHenRepository.timTheoMaLuotKham(maGon.toUpperCase(Locale.ROOT));
        }
        if (MaNguoiBenh.DANG.matcher(maGon).matches()) {
            return hoSoNguoiBenhService.timTheoMa(maGon).flatMap(hoSo -> chonLichHen(hoSo.getId(), idBacSi));
        }
        if (DANG_MA_PHIEU_KHAM.matcher(maGon).matches()) {
            // 3 loại token cùng dạng: mã phiếu khám trước, rồi token QR hồ sơ, rồi mã sổ khám của 1 lượt.
            // Collation của các cột không phân biệt hoa thường: token phải khớp từng ký tự
            Optional<LichHen> theoPhieuKham = lichHenRepository.timTheoMaPhieuKham(maGon)
                    .filter(timThay -> timThay.getMaTokenPhieuKham().equals(maGon));
            if (theoPhieuKham.isPresent()) {
                return theoPhieuKham;
            }
            Optional<HoSoBenhNhan> hoSo = hoSoNguoiBenhService.timTheoMa(maGon);
            if (hoSo.isPresent()) {
                return chonLichHen(hoSo.get().getId(), idBacSi);
            }
            return hoSoBenhAnChiDocRepository.timTheoMaSoKham(maGon)
                    .filter(benhAn -> maGon.equals(benhAn.getMaTokenSoKham()))
                    .map(HoSoBenhAn::getLichHen);
        }
        return Optional.empty();
    }

    /**
     * Lịch hẹn của hồ sơ khi tra bằng mã người bệnh: lịch DA_XAC_NHAN hôm nay có giờ khám gần lúc này nhất, rồi lịch
     * DA_XAC_NHAN sắp tới sớm nhất, rồi lịch có giờ khám muộn nhất. Lịch DA_XAC_NHAN đọc từ đầu ngày hôm nay, sớm nhất
     * trước, nên hồ sơ có rất nhiều lịch tương lai vẫn không mất lịch hôm nay.
     */
    private Optional<LichHen> chonLichHen(Long idHoSo, Long idBacSi) {
        LocalDateTime bayGio = LocalDateTime.now();
        LocalDate homNay = bayGio.toLocalDate();
        List<LichHen> conHieuLuc = lichHenRepository.timCuaHoSoTuLuc(idHoSo, idBacSi, TrangThaiLichHen.DA_XAC_NHAN,
                homNay.atStartOfDay(), Limit.of(SO_LICH_TOI_DA_KHI_CHON));
        Optional<LichHen> homNayGanNhat = conHieuLuc.stream()
                .filter(l -> l.getKhungGio().getGioBatDau().toLocalDate().equals(homNay))
                .min(Comparator.comparing(
                        (LichHen l) -> Math.abs(Duration.between(bayGio, l.getKhungGio().getGioBatDau()).toSeconds())));
        if (homNayGanNhat.isPresent()) {
            return homNayGanNhat;
        }
        Optional<LichHen> sapToi = conHieuLuc.stream()
                .filter(l -> l.getKhungGio().getGioBatDau().isAfter(bayGio))
                .findFirst();
        return sapToi.isPresent() ? sapToi
                : lichHenRepository.timCuaHoSoChoTraCuu(idHoSo, idBacSi, Limit.of(1)).stream().findFirst();
    }

    /** Máy quét QR trả cả link phiếu khám: lấy đoạn cuối đường dẫn, bỏ query và fragment. */
    private static String boDuongDan(String ma) {
        if (!ma.contains("/")) {
            return ma;
        }
        String duongDan = ma.split("[?#]", 2)[0];
        String[] cacDoan = duongDan.split("/");
        for (int i = cacDoan.length - 1; i >= 0; i--) {
            if (!cacDoan[i].isBlank()) {
                return cacDoan[i].trim();
            }
        }
        return "";
    }

    @Override
    @Transactional
    public void danhDauDaDoiChieu(Long idLichHen) {
        layTheoId(idLichHen).setCanDoiChieu(false);
    }

}
