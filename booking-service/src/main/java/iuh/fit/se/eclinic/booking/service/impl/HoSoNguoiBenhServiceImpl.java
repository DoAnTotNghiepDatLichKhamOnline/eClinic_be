package iuh.fit.se.eclinic.booking.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhResponse;
import iuh.fit.se.eclinic.booking.dto.response.HoSoNguoiBenhTomTatResponse;
import iuh.fit.se.eclinic.booking.mapper.HoSoNguoiBenhMapper;
import iuh.fit.se.eclinic.booking.repository.GopHoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhAnChiDocRepository;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository.ThongKeDaKham;
import iuh.fit.se.eclinic.booking.repository.SoDienThoaiHoSoRepository;
import iuh.fit.se.eclinic.booking.service.GioiHanXemSoKhamService;
import iuh.fit.se.eclinic.booking.service.HoSoNguoiBenhService;
import iuh.fit.se.eclinic.booking.util.CheThongTin;
import iuh.fit.se.eclinic.booking.util.MaQr;
import iuh.fit.se.eclinic.common.config.SoKhamProperties;
import iuh.fit.se.eclinic.common.entity.booking.GopHoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.medical.HoSoBenhAn;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.security.NguoiDungHienTai;
import iuh.fit.se.eclinic.common.util.MaNguoiBenh;
import lombok.RequiredArgsConstructor;

/**
 * Chỉ phụ thuộc repository, mapper, cấu hình và bộ đếm nhập sai: LichHenServiceImpl và QuanLyHoSoBenhNhanServiceImpl
 * dùng {@link #timTheoMa}, nên ở đây không được gọi ngược lại service nào.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HoSoNguoiBenhServiceImpl implements HoSoNguoiBenhService {

    /** Dạng của TokenNgauNhien.tao(): 256 bit, base64url không đệm = 43 ký tự (token hồ sơ và mã sổ khám). */
    private static final Pattern DANG_TOKEN = Pattern.compile("[A-Za-z0-9_-]{43}");

    private static final int SO_KY_TU_DOI_CHIEU = 4;

    private final HoSoBenhNhanRepository hoSoBenhNhanRepository;
    private final GopHoSoBenhNhanRepository gopHoSoBenhNhanRepository;
    private final HoSoBenhAnChiDocRepository hoSoBenhAnChiDocRepository;
    private final LichHenRepository lichHenRepository;
    private final SoDienThoaiHoSoRepository soDienThoaiHoSoRepository;
    private final HoSoNguoiBenhMapper hoSoNguoiBenhMapper;
    private final SoKhamProperties soKhamProperties;
    private final GioiHanXemSoKhamService gioiHanXemSoKhamService;

    /** Hồ sơ tìm được và mã lượt khám chọn sẵn (chỉ khi mở bằng mã sổ khám của 1 lượt). */
    private record KetQuaTim(HoSoBenhNhan hoSo, String maLuotKhamChon) {
    }

    @Override
    public Optional<HoSoBenhNhan> timTheoMa(String ma) {
        String maGon = ma == null ? "" : ma.trim();
        if (MaNguoiBenh.DANG.matcher(maGon).matches()) {
            String maHoa = maGon.toUpperCase(Locale.ROOT);
            return hoSoBenhNhanRepository.findByMaNguoiBenh(maHoa)
                    .or(() -> gopHoSoBenhNhanRepository.timBiDanhTheoMaNguoiBenh(maHoa)
                            .map(GopHoSoBenhNhan::getHoSoGiu));
        }
        if (DANG_TOKEN.matcher(maGon).matches()) {
            // Collation của cột không phân biệt hoa thường; token phải khớp từng ký tự
            return hoSoBenhNhanRepository.findByMaTokenNguoiBenh(maGon)
                    .filter(hoSo -> maGon.equals(hoSo.getMaTokenNguoiBenh()))
                    .or(() -> gopHoSoBenhNhanRepository.timBiDanhTheoToken(maGon)
                            .filter(gop -> maGon.equals(gop.getMaTokenNguoiBenhBiGop()))
                            .map(GopHoSoBenhNhan::getHoSoGiu));
        }
        return Optional.empty();
    }

    @Override
    public HoSoNguoiBenhTomTatResponse tomTat(String ma) {
        KetQuaTim ketQua = tim(ma);
        return toTomTat(ketQua.hoSo(), ketQua.maLuotKhamChon());
    }

    @Override
    public HoSoNguoiBenhResponse xem(String ma, String bonSoCuoi) {
        KetQuaTim ketQua = tim(ma);
        HoSoBenhNhan hoSo = ketQua.hoSo();
        if (!laChu(hoSo)) {
            kiemTraBonSoCuoi(hoSo, bonSoCuoi);
        }
        return dayDu(hoSo, ketQua.maLuotKhamChon());
    }

    @Override
    public HoSoNguoiBenhResponse dayDu(HoSoBenhNhan hoSo, String maLuotKhamChon) {
        List<LichHen> daKham = lichHenRepository.timDaKhamCuaHoSo(hoSo.getId());
        Map<Long, HoSoBenhAn> benhAnTheoLichHen = daKham.isEmpty() ? Map.of()
                : hoSoBenhAnChiDocRepository.timTheoLichHenKemDonThuoc(daKham.stream().map(LichHen::getId).toList())
                        .stream()
                        .collect(Collectors.toMap(benhAn -> benhAn.getLichHen().getId(), Function.identity()));
        return new HoSoNguoiBenhResponse(toTomTat(hoSo, maLuotKhamChon), hoSoNguoiBenhMapper.toBenhNhan(hoSo),
                daKham.stream()
                        .map(lichHen -> hoSoNguoiBenhMapper.toLuotKham(lichHen, benhAnTheoLichHen.get(lichHen.getId())))
                        .toList());
    }

    @Override
    public byte[] taoQr(String ma, Integer kichThuoc) {
        HoSoBenhNhan hoSo = tim(ma).hoSo();
        return MaQr.taoPng(soKhamProperties.lienKetHoSo(hoSo.getMaTokenNguoiBenh()),
                kichThuoc != null ? kichThuoc : soKhamProperties.kichThuocQr());
    }

    /** Mã người bệnh / token hồ sơ, rồi mã sổ khám của 1 lượt; chuỗi sai dạng không chạm tới DB. */
    private KetQuaTim tim(String ma) {
        Optional<HoSoBenhNhan> hoSo = timTheoMa(ma);
        if (hoSo.isPresent()) {
            return new KetQuaTim(hoSo.get(), null);
        }
        String maGon = ma == null ? "" : ma.trim();
        if (DANG_TOKEN.matcher(maGon).matches()) {
            Optional<KetQuaTim> theoSoKham = hoSoBenhAnChiDocRepository.timTheoMaSoKham(maGon)
                    .filter(benhAn -> maGon.equals(benhAn.getMaTokenSoKham()))
                    .map(benhAn -> new KetQuaTim(benhAn.getLichHen().getHoSoBenhNhan(),
                            benhAn.getLichHen().getMaLuotKham()));
            if (theoSoKham.isPresent()) {
                return theoSoKham.get();
            }
        }
        throw new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.hoSoNguoiBenh");
    }

    private HoSoNguoiBenhTomTatResponse toTomTat(HoSoBenhNhan hoSo, String maLuotKhamChon) {
        ThongKeDaKham thongKe = lichHenRepository.thongKeDaKham(hoSo.getId());
        LocalDate ngaySinh = hoSo.getNgaySinh();
        return new HoSoNguoiBenhTomTatResponse(hoSo.getMaNguoiBenh(), hoSo.getMaTokenNguoiBenh(),
                soKhamProperties.lienKetHoSo(hoSo.getMaTokenNguoiBenh()), CheThongTin.hoTen(hoSo.getHoTen()),
                ngaySinh == null ? null : ngaySinh.getYear(), thongKe.getSoLuot(),
                thongKe.getGanNhat() == null ? null : thongKe.getGanNhat().toLocalDate(), maLuotKhamChon, laChu(hoSo));
    }

    /** 4 số cuối phải khớp 1 SĐT của hồ sơ; sai đủ số lần thì khoá theo hồ sơ như sổ khám. */
    private void kiemTraBonSoCuoi(HoSoBenhNhan hoSo, String bonSoCuoi) {
        if (bonSoCuoi == null || bonSoCuoi.isBlank()) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.bonSoCuoi");
        }
        String khoa = GioiHanXemSoKhamService.khoaHoSoNguoiBenh(hoSo.getId());
        gioiHanXemSoKhamService.kiemTraKhoa(khoa);
        List<String> cacSo = new ArrayList<>(soDienThoaiHoSoRepository.soDienThoaiCuaHoSo(List.of(hoSo.getId())));
        cacSo.add(hoSo.getSoDienThoai());
        if (!khopMotSo(cacSo, bonSoCuoi)) {
            gioiHanXemSoKhamService.ghiNhanSai(khoa);
            throw new LoiNghiepVu(MaLoi.SO_DIEN_THOAI_KHONG_KHOP, "loi.SO_DIEN_THOAI_KHONG_KHOP.hoSoNguoiBenh");
        }
        gioiHanXemSoKhamService.xoa(khoa);
    }

    /** So mọi SĐT, không dừng sớm khi đã khớp: thời gian trả lời không cho biết SĐT thứ mấy khớp. */
    private static boolean khopMotSo(List<String> cacSo, String bonSoCuoi) {
        byte[] nhap = bonSoCuoi.getBytes(StandardCharsets.UTF_8);
        boolean khop = false;
        for (String so : cacSo) {
            if (so == null || so.length() < SO_KY_TU_DOI_CHIEU) {
                continue;
            }
            byte[] cuoi = so.substring(so.length() - SO_KY_TU_DOI_CHIEU).getBytes(StandardCharsets.UTF_8);
            khop |= MessageDigest.isEqual(cuoi, nhap);
        }
        return khop;
    }

    /** Chủ hồ sơ: tài khoản đang đăng nhập đã liên kết (đã xác minh) với hồ sơ; người lưu hồ sơ làm người thân thì không. */
    private static boolean laChu(HoSoBenhNhan hoSo) {
        return NguoiDungHienTai.daDangNhap() && hoSo.getTaiKhoan() != null
                && hoSo.getTaiKhoan().getId().equals(NguoiDungHienTai.layIdTaiKhoan())
                && hoSo.getTrangThaiLienKet() == TrangThaiLienKet.DA_LIEN_KET;
    }

}
