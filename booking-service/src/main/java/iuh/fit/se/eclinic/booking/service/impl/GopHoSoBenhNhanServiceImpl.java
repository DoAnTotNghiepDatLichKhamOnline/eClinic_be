package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.response.YeuCauGopHoSoResponse;
import iuh.fit.se.eclinic.booking.repository.GopHoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository.SoLichHenTheoHoSo;
import iuh.fit.se.eclinic.booking.repository.SoDienThoaiHoSoRepository;
import iuh.fit.se.eclinic.booking.service.GopHoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.KetQuaGop;
import iuh.fit.se.eclinic.booking.service.KetQuaSuaHoSo;
import iuh.fit.se.eclinic.booking.util.CheThongTin;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.entity.booking.GopHoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;
import iuh.fit.se.eclinic.common.enums.TrangThaiGopHoSo;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

/**
 * Gộp hồ sơ bệnh nhân trùng CCCD. Hồ sơ giữ (T) đang có số CCCD; hồ sơ bị gộp (S) chưa có CCCD (sửa hồ sơ không cho đổi
 * số CCCD đã có), nên T không bao giờ bị xoá và số CCCD không bao giờ phải chuyển chỗ. Thứ tự khoá như lúc đặt lịch: SĐT
 * (khoa_so_dien_thoai, tăng dần) -> hồ sơ (id nhỏ trước) -> dòng gop_ho_so_benh_nhan.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GopHoSoBenhNhanServiceImpl implements GopHoSoBenhNhanService {

    private final GopHoSoBenhNhanRepository gopHoSoBenhNhanRepository;
    private final HoSoBenhNhanRepository hoSoBenhNhanRepository;
    private final SoDienThoaiHoSoRepository soDienThoaiHoSoRepository;
    private final LichHenRepository lichHenRepository;
    private final EntityManager entityManager;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional
    public KetQuaSuaHoSo suaRoiGop(Long idGiu, Long idBiGop, SuaHoSoBenhNhanRequest request, LoaiNguoiThucHien loai,
            Long idTaiKhoan, Long idLichHen) {
        HaiHoSo hai = khoa(idGiu, idBiGop, request.soDienThoai());
        HoSoBenhNhan giu = hai.giu();
        HoSoBenhNhan biGop = hai.biGop();
        // Bên gọi tra số CCCD lúc chưa khoá: lần sửa khác vừa đổi 1 trong 2 hồ sơ thì người dùng thử lại
        if (!Objects.equals(request.cccd(), giu.getCccd()) || biGop.getCccd() != null) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_DA_THAY_DOI);
        }
        HoSoBenhNhanForm.gan(biGop, request);
        hoSoBenhNhanRepository.saveAndFlush(biGop);
        soDienThoaiHoSoRepository.ghiNhan(biGop.getId(), biGop.getSoDienThoai(), LocalDateTime.now());

        GopHoSoBenhNhan yeuCau = new GopHoSoBenhNhan();
        yeuCau.setHoSoGiu(giu);
        yeuCau.setIdHoSoBiGop(biGop.getId());
        yeuCau.setCccd(giu.getCccd());
        yeuCau.setLoaiNguoiYeuCau(loai);
        yeuCau.setTaiKhoanYeuCau(entityManager.getReference(TaiKhoan.class, idTaiKhoan));
        yeuCau.setLichHen(idLichHen == null ? null : entityManager.getReference(LichHen.class, idLichHen));
        if (giu.getTaiKhoan() != null && biGop.getTaiKhoan() != null) {
            // 2 tài khoản khác nhau: không tự gộp, số CCCD ở lại hồ sơ giữ, quản trị viên quyết định
            Optional<GopHoSoBenhNhan> daCo = gopHoSoBenhNhanRepository.findFirstByHoSoGiuIdAndIdHoSoBiGopAndTrangThai(
                    giu.getId(), biGop.getId(), TrangThaiGopHoSo.CHO_DUYET);
            if (daCo.isEmpty()) {
                yeuCau.setTrangThai(TrangThaiGopHoSo.CHO_DUYET);
                gopHoSoBenhNhanRepository.saveAndFlush(yeuCau);
                log.info("{} id={} nhập CCCD của hồ sơ id={} cho hồ sơ id={}: 2 tài khoản, gửi quản trị viên duyệt"
                        + " (yêu cầu id={})", loai, idTaiKhoan, giu.getId(), biGop.getId(), yeuCau.getId());
            } else if (daCo.get().getLoaiNguoiYeuCau() == LoaiNguoiThucHien.TAI_KHOAN) {
                // Bệnh nhân đã tự nhập đúng số này: nhân viên xác nhận, yêu cầu thành của nhân viên (mở cổng hoàn thành khám)
                GopHoSoBenhNhan cuaBenhNhan = daCo.get();
                cuaBenhNhan.setLoaiNguoiYeuCau(loai);
                cuaBenhNhan.setTaiKhoanYeuCau(yeuCau.getTaiKhoanYeuCau());
                cuaBenhNhan.setLichHen(yeuCau.getLichHen());
                gopHoSoBenhNhanRepository.saveAndFlush(cuaBenhNhan);
                log.info("{} id={} xác nhận số CCCD bệnh nhân tự nhập (yêu cầu id={})", loai, idTaiKhoan,
                        cuaBenhNhan.getId());
            }
            return new KetQuaSuaHoSo(biGop.getId(), KetQuaGop.CHO_DUYET);
        }
        gop(giu, biGop, yeuCau);
        return new KetQuaSuaHoSo(idGiu, KetQuaGop.DA_GOP);
    }

    @Override
    @Transactional
    public void yeuCauGopChoDuyet(Long idGiu, Long idBiGop, String cccd, Long idTaiKhoan) {
        HaiHoSo hai = khoa(idGiu, idBiGop, null);
        HoSoBenhNhan giu = hai.giu();
        HoSoBenhNhan biGop = hai.biGop();
        // Bên gọi tra số CCCD lúc chưa khoá: lần sửa khác vừa đổi 1 trong 2 hồ sơ thì người dùng thử lại
        if (!Objects.equals(cccd, giu.getCccd()) || biGop.getCccd() != null) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_DA_THAY_DOI);
        }
        if (gopHoSoBenhNhanRepository.existsByIdHoSoBiGopAndTrangThai(idBiGop, TrangThaiGopHoSo.CHO_DUYET)) {
            throw new LoiNghiepVu(MaLoi.XUNG_DOT_DU_LIEU, "loi.XUNG_DOT_DU_LIEU.cccdDangChoDuyet");
        }
        GopHoSoBenhNhan yeuCau = new GopHoSoBenhNhan();
        yeuCau.setHoSoGiu(giu);
        yeuCau.setIdHoSoBiGop(idBiGop);
        yeuCau.setCccd(cccd);
        yeuCau.setLoaiNguoiYeuCau(LoaiNguoiThucHien.TAI_KHOAN);
        yeuCau.setTaiKhoanYeuCau(entityManager.getReference(TaiKhoan.class, idTaiKhoan));
        yeuCau.setTrangThai(TrangThaiGopHoSo.CHO_DUYET);
        gopHoSoBenhNhanRepository.saveAndFlush(yeuCau);
        log.info("Tài khoản id={} tự nhập CCCD của hồ sơ id={} cho hồ sơ id={}: gửi quản trị viên duyệt (yêu cầu id={})",
                idTaiKhoan, idGiu, idBiGop, yeuCau.getId());
    }

    @Override
    @Transactional
    public void duyet(Long idYeuCau, Long idQuanTri) {
        GopHoSoBenhNhan docTruoc = gopHoSoBenhNhanRepository.findById(idYeuCau)
                .orElseThrow(() -> new LoiKhongTimThay("GopHoSoBenhNhan", idYeuCau));
        kiemTraChoDuyet(docTruoc);
        Long idGiu = docTruoc.getHoSoGiu().getId();
        Long idBiGop = docTruoc.getIdHoSoBiGop();
        if (!hoSoBenhNhanRepository.existsById(idBiGop)) {
            throw khongConHopLe();
        }
        // Khoá SĐT và hồ sơ trước, dòng yêu cầu sau (thứ tự khoá chung)
        HaiHoSo hai = khoa(idGiu, idBiGop, null);
        GopHoSoBenhNhan yeuCau = gopHoSoBenhNhanRepository.findByIdForUpdate(idYeuCau)
                .orElseThrow(() -> new LoiKhongTimThay("GopHoSoBenhNhan", idYeuCau));
        entityManager.refresh(yeuCau);
        kiemTraChoDuyet(yeuCau);
        if (!yeuCau.getCccd().equals(hai.giu().getCccd()) || hai.biGop().getCccd() != null) {
            throw khongConHopLe();
        }
        yeuCau.setTaiKhoanXuLy(entityManager.getReference(TaiKhoan.class, idQuanTri));
        gop(hai.giu(), hai.biGop(), yeuCau);
    }

    @Override
    @Transactional
    public void tuChoi(Long idYeuCau, String lyDo, Long idQuanTri) {
        GopHoSoBenhNhan yeuCau = gopHoSoBenhNhanRepository.findByIdForUpdate(idYeuCau)
                .orElseThrow(() -> new LoiKhongTimThay("GopHoSoBenhNhan", idYeuCau));
        kiemTraChoDuyet(yeuCau);
        yeuCau.setTrangThai(TrangThaiGopHoSo.TU_CHOI);
        yeuCau.setLyDoTuChoi(HoSoBenhNhanForm.rongThanhNull(lyDo));
        yeuCau.setTaiKhoanXuLy(entityManager.getReference(TaiKhoan.class, idQuanTri));
        yeuCau.setNgayXuLy(LocalDateTime.now());
        log.info("Quản trị viên id={} từ chối gộp hồ sơ id={} vào hồ sơ id={} (yêu cầu id={})", idQuanTri,
                yeuCau.getIdHoSoBiGop(), yeuCau.getHoSoGiu().getId(), idYeuCau);
    }

    @Override
    public TrangDuLieu<YeuCauGopHoSoResponse> choDuyet(int trang, int kichThuoc) {
        Page<GopHoSoBenhNhan> ketQua = gopHoSoBenhNhanRepository.timTheoTrangThai(TrangThaiGopHoSo.CHO_DUYET,
                PageRequest.of(trang, kichThuoc));
        List<Long> idCacBiGop = ketQua.getContent().stream().map(GopHoSoBenhNhan::getIdHoSoBiGop).toList();
        Map<Long, HoSoBenhNhan> biGop = hoSoBenhNhanRepository.findAllById(idCacBiGop).stream()
                .collect(Collectors.toMap(HoSoBenhNhan::getId, Function.identity()));
        List<Long> idCacHoSo = Stream.concat(idCacBiGop.stream(),
                ketQua.getContent().stream().map(yeuCau -> yeuCau.getHoSoGiu().getId())).distinct().toList();
        Map<Long, Long> soLichHen = idCacHoSo.isEmpty() ? Map.of()
                : lichHenRepository.demTheoHoSo(idCacHoSo).stream()
                        .collect(Collectors.toMap(SoLichHenTheoHoSo::getIdHoSo, SoLichHenTheoHoSo::getSoLichHen));
        return TrangDuLieu.tu(ketQua.map(yeuCau -> new YeuCauGopHoSoResponse(yeuCau.getId(),
                CheThongTin.cccdGiuBonSoCuoi(yeuCau.getCccd()), yeuCau.getLoaiNguoiYeuCau(),
                yeuCau.getTaiKhoanYeuCau().getHoTen(), yeuCau.getNgayTao(),
                toHoSo(yeuCau.getHoSoGiu(), soLichHen),
                toHoSo(biGop.get(yeuCau.getIdHoSoBiGop()), soLichHen))));
    }

    private record HaiHoSo(HoSoBenhNhan giu, HoSoBenhNhan biGop) {
    }

    /**
     * Khoá các SĐT của 2 hồ sơ (kèm SĐT vừa nhập) theo thứ tự tăng dần, rồi 2 hồ sơ theo id tăng dần. Lần đặt lịch khớp
     * hồ sơ bị gộp theo SĐT phải chờ tới khi gộp xong, rồi thấy hồ sơ giữ qua các dòng SĐT đã chuyển.
     */
    private HaiHoSo khoa(Long idGiu, Long idBiGop, String soDienThoaiThem) {
        TreeSet<String> cacSoDienThoai = new TreeSet<>(
                soDienThoaiHoSoRepository.soDienThoaiCuaHoSo(List.of(idGiu, idBiGop)));
        if (soDienThoaiThem != null) {
            cacSoDienThoai.add(soDienThoaiThem);
        }
        LocalDateTime luc = LocalDateTime.now();
        cacSoDienThoai.forEach(soDienThoai -> soDienThoaiHoSoRepository.khoaSoDienThoai(soDienThoai, luc));
        HoSoBenhNhan truoc = khoaHoSo(Math.min(idGiu, idBiGop));
        HoSoBenhNhan sau = khoaHoSo(Math.max(idGiu, idBiGop));
        return idGiu < idBiGop ? new HaiHoSo(truoc, sau) : new HaiHoSo(sau, truoc);
    }

    /** Khoá rồi đọc lại: bên gọi có thể đã đọc hồ sơ này (chưa khoá) vào persistence context từ trước. */
    private HoSoBenhNhan khoaHoSo(Long id) {
        HoSoBenhNhan hoSo = hoSoBenhNhanRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new LoiKhongTimThay("HoSoBenhNhan", id));
        entityManager.refresh(hoSo);
        return hoSo;
    }

    /** Chuyển mọi thứ của S sang T, ghi nhật ký + bí danh vào {@code yeuCau}, rồi xoá S (xoá persistence context). */
    private void gop(HoSoBenhNhan giu, HoSoBenhNhan biGop, GopHoSoBenhNhan yeuCau) {
        Long idGiu = giu.getId();
        Long idBiGop = biGop.getId();
        Map<String, Object> truocGop = new LinkedHashMap<>();
        truocGop.put("hoSoGiu", anhChup(giu));
        truocGop.put("hoSoBiGop", anhChup(biGop));
        String duLieuTruocGop = jsonMapper.writeValueAsString(truocGop);

        // Tài khoản: chỉ S có thì chuyển sang T; cả 2 có (quản trị viên đã duyệt) thì T giữ tài khoản của nó
        TaiKhoan taiKhoanBiGop = biGop.getTaiKhoan();
        if (taiKhoanBiGop != null && giu.getTaiKhoan() == null) {
            TrangThaiLienKet trangThaiLienKet = biGop.getTrangThaiLienKet();
            biGop.setTaiKhoan(null);
            biGop.setTrangThaiLienKet(TrangThaiLienKet.CHUA_LIEN_KET);
            // Flush trước: UNIQUE id_tai_khoan
            hoSoBenhNhanRepository.saveAndFlush(biGop);
            giu.setTaiKhoan(taiKhoanBiGop);
            giu.setTrangThaiLienKet(trangThaiLienKet);
        }

        // Dữ liệu mới nhất thắng: S vừa được đối chiếu giấy tờ
        giu.setHoTen(biGop.getHoTen());
        giu.setSoDienThoai(biGop.getSoDienThoai());
        if (biGop.getNgaySinh() != null) {
            giu.setNgaySinh(biGop.getNgaySinh());
        }
        if (biGop.getGioiTinh() != null) {
            giu.setGioiTinh(biGop.getGioiTinh());
        }
        if (biGop.getDiaChi() != null) {
            giu.setDiaChi(biGop.getDiaChi());
        }
        if (biGop.getSoBaoHiemYTe() != null) {
            giu.setSoBaoHiemYTe(biGop.getSoBaoHiemYTe());
        }
        giu.setTienSuBenhLy(noiTienSu(giu.getTienSuBenhLy(), biGop.getTienSuBenhLy()));
        hoSoBenhNhanRepository.saveAndFlush(giu);

        List<String> soDong = new ArrayList<>();
        soDong.add("sdtTrung=" + gopHoSoBenhNhanRepository.gopSoDienThoaiTrung(idGiu, idBiGop));
        soDong.add("sdtXoa=" + gopHoSoBenhNhanRepository.xoaSoDienThoaiTrung(idGiu, idBiGop));
        soDong.add("sdtChuyen=" + gopHoSoBenhNhanRepository.chuyenSoDienThoai(idGiu, idBiGop));
        soDong.add("nguoiThanXoa=" + gopHoSoBenhNhanRepository.xoaNguoiThanTrung(idGiu, idBiGop));
        soDong.add("nguoiThanChuyen=" + gopHoSoBenhNhanRepository.chuyenNguoiThan(idGiu, idBiGop));
        soDong.add("lichHen=" + gopHoSoBenhNhanRepository.chuyenLichHen(idGiu, idBiGop));
        soDong.add("benhAn=" + gopHoSoBenhNhanRepository.chuyenHoSoBenhAn(idGiu, idBiGop));
        gopHoSoBenhNhanRepository.gopTuChoiLienKet(idGiu, idBiGop);
        if (giu.getTaiKhoan() != null) {
            // Hồ sơ của chính tài khoản không còn là "người thân đã lưu" của nó
            soDong.add("nguoiThanCuaChinhTaiKhoan=" + gopHoSoBenhNhanRepository
                    .xoaNguoiThanCuaChinhTaiKhoan(giu.getTaiKhoan().getId(), idGiu, idBiGop));
        }

        LocalDateTime luc = LocalDateTime.now();
        yeuCau.setTrangThai(TrangThaiGopHoSo.DA_GOP);
        yeuCau.setHoSoGiu(giu);
        yeuCau.setIdHoSoBiGop(idBiGop);
        yeuCau.setMaNguoiBenhBiGop(biGop.getMaNguoiBenh());
        yeuCau.setMaTokenNguoiBenhBiGop(biGop.getMaTokenNguoiBenh());
        yeuCau.setDuLieuTruocGop(duLieuTruocGop);
        yeuCau.setNgayXuLy(luc);
        gopHoSoBenhNhanRepository.saveAndFlush(yeuCau);
        int daHuy = gopHoSoBenhNhanRepository.huyYeuCauCuaHoSo(idBiGop, yeuCau.getId(), luc);
        String maNguoiBenhGiu = giu.getMaNguoiBenh();
        String maNguoiBenhBiGop = biGop.getMaNguoiBenh();
        gopHoSoBenhNhanRepository.xoaHoSo(idBiGop);
        log.info("Gộp hồ sơ bệnh nhân id={} ({}) vào id={} ({}), yêu cầu id={}, {}, yêu cầu khác huỷ={}", idBiGop,
                maNguoiBenhBiGop, idGiu, maNguoiBenhGiu, yeuCau.getId(), String.join(", ", soDong), daHuy);
    }

    private static Map<String, Object> anhChup(HoSoBenhNhan hoSo) {
        Map<String, Object> anh = new LinkedHashMap<>();
        anh.put("id", hoSo.getId());
        anh.put("maNguoiBenh", hoSo.getMaNguoiBenh());
        anh.put("cccd", hoSo.getCccd());
        anh.put("hoTen", hoSo.getHoTen());
        anh.put("ngaySinh", hoSo.getNgaySinh() == null ? null : hoSo.getNgaySinh().toString());
        anh.put("gioiTinh", hoSo.getGioiTinh());
        anh.put("soDienThoai", hoSo.getSoDienThoai());
        anh.put("diaChi", hoSo.getDiaChi());
        anh.put("soBaoHiemYTe", hoSo.getSoBaoHiemYTe());
        anh.put("tienSuBenhLy", hoSo.getTienSuBenhLy());
        anh.put("idTaiKhoan", hoSo.getTaiKhoan() == null ? null : hoSo.getTaiKhoan().getId());
        anh.put("trangThaiLienKet", hoSo.getTrangThaiLienKet());
        anh.put("ngayTao", hoSo.getNgayTao() == null ? null : hoSo.getNgayTao().toString());
        return anh;
    }

    /** Tiền sử của T, rồi của S xuống dòng mới khi cả 2 có và khác nhau. */
    private static String noiTienSu(String cuaGiu, String cuaBiGop) {
        boolean giuRong = cuaGiu == null || cuaGiu.isBlank();
        boolean biGopRong = cuaBiGop == null || cuaBiGop.isBlank();
        if (biGopRong || cuaBiGop.trim().equals(giuRong ? null : cuaGiu.trim())) {
            return cuaGiu;
        }
        return giuRong ? cuaBiGop : cuaGiu + "\n" + cuaBiGop;
    }

    private static void kiemTraChoDuyet(GopHoSoBenhNhan yeuCau) {
        if (yeuCau.getTrangThai() != TrangThaiGopHoSo.CHO_DUYET) {
            throw new LoiNghiepVu(MaLoi.XUNG_DOT_DU_LIEU, "loi.XUNG_DOT_DU_LIEU.yeuCauGopDaXuLy");
        }
    }

    private static LoiNghiepVu khongConHopLe() {
        return new LoiNghiepVu(MaLoi.XUNG_DOT_DU_LIEU, "loi.XUNG_DOT_DU_LIEU.yeuCauGopKhongConHopLe");
    }

    private static YeuCauGopHoSoResponse.HoSo toHoSo(HoSoBenhNhan hoSo, Map<Long, Long> soLichHen) {
        if (hoSo == null) {
            return null;
        }
        TaiKhoan taiKhoan = hoSo.getTaiKhoan();
        return new YeuCauGopHoSoResponse.HoSo(hoSo.getId(), hoSo.getMaNguoiBenh(), hoSo.getHoTen(),
                hoSo.getNgaySinh(), hoSo.getSoDienThoai(), soLichHen.getOrDefault(hoSo.getId(), 0L),
                taiKhoan == null ? null
                        : new YeuCauGopHoSoResponse.TaiKhoan(taiKhoan.getId(), taiKhoan.getHoTen(),
                                taiKhoan.getEmail(), taiKhoan.getSoDienThoai()));
    }

}
