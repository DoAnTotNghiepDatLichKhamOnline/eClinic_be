package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import iuh.fit.se.eclinic.booking.dto.response.HoSoChoXacMinhResponse;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.LienKetHoSoBiTuChoiRepository;
import iuh.fit.se.eclinic.booking.repository.NguoiThanDaLuuRepository;
import iuh.fit.se.eclinic.booking.repository.SoDienThoaiHoSoRepository;
import iuh.fit.se.eclinic.booking.repository.TaiKhoanChiDocRepository;
import iuh.fit.se.eclinic.booking.service.LienKetHoSoService;
import iuh.fit.se.eclinic.booking.service.NguoiThanDaLuuService;
import iuh.fit.se.eclinic.booking.util.ChuanHoaTen;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.NguoiThanDaLuu;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.enums.TrangThaiTaiKhoan;
import iuh.fit.se.eclinic.common.enums.VaiTro;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import lombok.extern.slf4j.Slf4j;

/**
 * Gắn hồ sơ bệnh nhân có sẵn (tạo khi đặt lịch như khách) vào tài khoản bệnh nhân. thuLienKet chạy ở lần đọc đầu sau khi
 * đăng nhập (trang chủ, hồ sơ của tôi, đặt lịch), khi tài khoản chưa có hồ sơ:
 * <ol>
 * <li>Lượt đối chiếu SĐT, 1 lần cho mỗi tài khoản (đánh dấu ở doi_chieu_so_dien_thoai_tai_khoan; tài khoản có trước V52
 * được đánh dấu sẵn). Khoá SĐT rồi các hồ sơ chưa có tài khoản mang SĐT đó, bỏ hồ sơ quản trị viên đã từ chối cho tài
 * khoản này. Cùng họ tên chuẩn hoá và ngày sinh khai lúc đăng ký thì liên kết ngay (DA_LIEN_KET); chỉ cùng họ tên thì chờ
 * quản trị viên xác minh (CHO_XAC_MINH). Các hồ sơ còn lại cùng SĐT là người nhà: thành người thân đã lưu (không chép
 * CCCD / BHYT / địa chỉ / email vì không có OTP, quyền sở hữu SĐT chưa được chứng minh). Hồ sơ liên kết ngay mà có CCCD
 * thì các trẻ có lượt khám ghi CCCD đó là CCCD người giám hộ cũng thành người thân đã lưu.</li>
 * <li>Không gắn được theo SĐT: đường cũ theo CCCD khai lúc đăng ký (cccd_dang_ky, tài khoản đăng ký trước phase 5).</li>
 * </ol>
 * Không đặt {@code @Transactional} ở lớp: thuLienKet tự mở transaction riêng để bắt cả lỗi lúc commit.
 */
@Slf4j
@Service
public class LienKetHoSoServiceImpl implements LienKetHoSoService {

    private final HoSoBenhNhanRepository hoSoBenhNhanRepository;
    private final TaiKhoanChiDocRepository taiKhoanChiDocRepository;
    private final LienKetHoSoBiTuChoiRepository lienKetHoSoBiTuChoiRepository;
    private final NguoiThanDaLuuRepository nguoiThanDaLuuRepository;
    private final LichHenRepository lichHenRepository;
    private final SoDienThoaiHoSoRepository soDienThoaiHoSoRepository;
    private final TransactionTemplate giaoDichRieng;

    public LienKetHoSoServiceImpl(HoSoBenhNhanRepository hoSoBenhNhanRepository,
            TaiKhoanChiDocRepository taiKhoanChiDocRepository,
            LienKetHoSoBiTuChoiRepository lienKetHoSoBiTuChoiRepository,
            NguoiThanDaLuuRepository nguoiThanDaLuuRepository, LichHenRepository lichHenRepository,
            SoDienThoaiHoSoRepository soDienThoaiHoSoRepository, PlatformTransactionManager transactionManager) {
        this.hoSoBenhNhanRepository = hoSoBenhNhanRepository;
        this.taiKhoanChiDocRepository = taiKhoanChiDocRepository;
        this.lienKetHoSoBiTuChoiRepository = lienKetHoSoBiTuChoiRepository;
        this.nguoiThanDaLuuRepository = nguoiThanDaLuuRepository;
        this.lichHenRepository = lichHenRepository;
        this.soDienThoaiHoSoRepository = soDienThoaiHoSoRepository;
        this.giaoDichRieng = new TransactionTemplate(transactionManager);
        this.giaoDichRieng.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public void thuLienKet(Long idTaiKhoan) {
        try {
            giaoDichRieng.executeWithoutResult(trangThai -> thuLienKetTrongGiaoDich(idTaiKhoan));
        } catch (RuntimeException e) {
            // 2 request cùng lúc: request sau vi phạm UNIQUE id_tai_khoan
            log.warn("Không liên kết được hồ sơ bệnh nhân cho tài khoản id={}: {}", idTaiKhoan, e.toString());
        }
    }

    private void thuLienKetTrongGiaoDich(Long idTaiKhoan) {
        TaiKhoan taiKhoan = taiKhoanChiDocRepository.findById(idTaiKhoan).orElse(null);
        if (taiKhoan == null || taiKhoan.getVaiTro() != VaiTro.BENH_NHAN
                || taiKhoan.getTrangThai() != TrangThaiTaiKhoan.DA_KICH_HOAT) {
            return;
        }
        if (hoSoBenhNhanRepository.findByTaiKhoanId(idTaiKhoan).isPresent()) {
            return;
        }
        if (taiKhoan.getSoDienThoai() != null && !soDienThoaiHoSoRepository.daDoiChieu(idTaiKhoan)
                && doiChieuSoDienThoai(taiKhoan)) {
            return;
        }
        if (taiKhoan.getCccdDangKy() != null) {
            lienKetTheoCccdDangKy(taiKhoan);
        }
    }

    /**
     * Lượt đối chiếu SĐT, 1 lần cho mỗi tài khoản (đánh dấu ở doi_chieu_so_dien_thoai_tai_khoan). Khoá SĐT rồi các hồ sơ
     * chưa có tài khoản mang SĐT đó, đúng thứ tự khoá của đặt lịch và gộp hồ sơ (SĐT -> hồ sơ).
     *
     * @return true nếu đã gắn 1 hồ sơ vào tài khoản (liên kết ngay hoặc chờ xác minh)
     */
    private boolean doiChieuSoDienThoai(TaiKhoan taiKhoan) {
        Long idTaiKhoan = taiKhoan.getId();
        String soDienThoai = taiKhoan.getSoDienThoai();
        LocalDateTime bayGio = LocalDateTime.now();
        soDienThoaiHoSoRepository.khoaSoDienThoai(soDienThoai, bayGio);
        // 1 lần đọc khác của cùng tài khoản có thể vừa chạy xong lượt này trong lúc chờ khoá
        if (soDienThoaiHoSoRepository.daDoiChieu(idTaiKhoan)) {
            return false;
        }
        List<HoSoBenhNhan> ungVien = hoSoBenhNhanRepository.timChuaLienKetTheoSoDienThoaiForUpdate(soDienThoai)
                .stream()
                .filter(hoSo -> !daBiTuChoi(idTaiKhoan, hoSo.getId()))
                .toList();
        boolean cungTen = false;
        HoSoBenhNhan duocGan = null;
        // Không có OTP: chỉ liên kết ngay khi cùng SĐT + họ tên + ngày sinh khai lúc đăng ký
        for (HoSoBenhNhan hoSo : ungVien) {
            if (khopTen(taiKhoan, hoSo) && taiKhoan.getNgaySinh() != null
                    && taiKhoan.getNgaySinh().equals(hoSo.getNgaySinh())) {
                duocGan = hoSo;
                break;
            }
        }
        if (duocGan == null) {
            // Cùng tên, khác ngày sinh: có thể là chính người đó khai nhầm, quản trị viên xác minh
            duocGan = ungVien.stream().filter(hoSo -> khopTen(taiKhoan, hoSo)).findFirst().orElse(null);
        } else {
            cungTen = true;
        }
        if (duocGan != null) {
            lienKet(taiKhoan, duocGan, cungTen);
        }
        // Các hồ sơ khác cùng SĐT là người nhà (khác họ tên): lưu làm người thân để đặt lịch hộ nhanh hơn
        for (HoSoBenhNhan hoSo : ungVien) {
            if (hoSo != duocGan) {
                ganNguoiThan(taiKhoan, hoSo, bayGio);
            }
        }
        if (duocGan != null && cungTen && duocGan.getCccd() != null) {
            ganTreDoNguoiNayGiamHo(taiKhoan, duocGan, bayGio);
        }
        soDienThoaiHoSoRepository.ghiDoiChieu(idTaiKhoan, soDienThoai, bayGio);
        log.info("Đối chiếu SĐT cho tài khoản id={}: {} hồ sơ chưa liên kết, gắn hồ sơ id={}", idTaiKhoan,
                ungVien.size(), duocGan == null ? "-" : duocGan.getId());
        return duocGan != null;
    }

    /**
     * Hồ sơ vừa liên kết có CCCD: các trẻ có lượt khám ghi CCCD này là CCCD người giám hộ (bác sĩ đã nhập, kể cả trước khi
     * người giám hộ có tài khoản) thành người thân đã lưu. Bỏ qua hồ sơ đã thuộc tài khoản nào.
     */
    private void ganTreDoNguoiNayGiamHo(TaiKhoan taiKhoan, HoSoBenhNhan hoSoCuaMinh, LocalDateTime luc) {
        List<Long> idCacTre = lichHenRepository.idHoSoCoCccdGiamHo(hoSoCuaMinh.getCccd()).stream()
                .filter(id -> !id.equals(hoSoCuaMinh.getId()))
                .toList();
        if (idCacTre.isEmpty()) {
            return;
        }
        hoSoBenhNhanRepository.findAllById(idCacTre).stream()
                .filter(hoSo -> hoSo.getTaiKhoan() == null)
                .forEach(hoSo -> ganNguoiThan(taiKhoan, hoSo, luc));
    }

    /**
     * Thêm hồ sơ làm người thân đã lưu của tài khoản. Chỉ chép họ tên, ngày sinh, giới tính, SĐT: không chép CCCD, BHYT, địa
     * chỉ, email vì quyền sở hữu SĐT chưa được chứng minh. Đã có, thiếu ngày sinh / họ tên, hoặc đủ số tối đa thì bỏ qua.
     */
    private void ganNguoiThan(TaiKhoan taiKhoan, HoSoBenhNhan hoSo, LocalDateTime luc) {
        if (hoSo.getNgaySinh() == null || hoSo.getHoTen() == null
                || nguoiThanDaLuuRepository.findByTaiKhoanIdAndHoSoBenhNhanId(taiKhoan.getId(), hoSo.getId())
                        .isPresent()
                || nguoiThanDaLuuRepository.findByTaiKhoanIdOrderByLanDungCuoiDescIdDesc(taiKhoan.getId())
                        .size() >= NguoiThanDaLuuService.SO_NGUOI_TOI_DA) {
            return;
        }
        NguoiThanDaLuu nguoiThan = new NguoiThanDaLuu();
        nguoiThan.setTaiKhoan(taiKhoan);
        nguoiThan.setHoSoBenhNhan(hoSo);
        nguoiThan.setHoTen(ChuanHoaTen.gon(hoSo.getHoTen()));
        nguoiThan.setNgaySinh(hoSo.getNgaySinh());
        nguoiThan.setGioiTinh(hoSo.getGioiTinh());
        nguoiThan.setSoDienThoai(hoSo.getSoDienThoai() != null ? hoSo.getSoDienThoai() : taiKhoan.getSoDienThoai());
        nguoiThan.setLanDungCuoi(luc);
        nguoiThanDaLuuRepository.save(nguoiThan);
        log.info("Lưu hồ sơ id={} làm người thân của tài khoản id={}", hoSo.getId(), taiKhoan.getId());
    }

    private static boolean khopTen(TaiKhoan taiKhoan, HoSoBenhNhan hoSo) {
        return taiKhoan.getHoTen() != null && hoSo.getHoTen() != null
                && ChuanHoaTen.giongNhau(taiKhoan.getHoTen(), hoSo.getHoTen());
    }

    /** Đường cũ: tài khoản đăng ký trước phase 5 có khai CCCD (cccd_dang_ky). */
    private void lienKetTheoCccdDangKy(TaiKhoan taiKhoan) {
        Long idTaiKhoan = taiKhoan.getId();
        Optional<HoSoBenhNhan> timThay = hoSoBenhNhanRepository.findByCccdForUpdate(taiKhoan.getCccdDangKy());
        if (timThay.isEmpty()) {
            return;
        }
        HoSoBenhNhan hoSo = timThay.get();
        if (hoSo.getTaiKhoan() != null || daBiTuChoi(idTaiKhoan, hoSo.getId())) {
            return;
        }
        // Lúc này chỉ có họ tên và SĐT của tài khoản để đối chiếu
        boolean khop = khopTen(taiKhoan, hoSo) && taiKhoan.getSoDienThoai() != null
                && taiKhoan.getSoDienThoai().equals(hoSo.getSoDienThoai());
        lienKet(taiKhoan, hoSo, khop);
    }

    @Override
    public void lienKet(TaiKhoan taiKhoan, HoSoBenhNhan hoSo, boolean khop) {
        hoSo.setTaiKhoan(taiKhoan);
        hoSo.setTrangThaiLienKet(khop ? TrangThaiLienKet.DA_LIEN_KET : TrangThaiLienKet.CHO_XAC_MINH);
        hoSoBenhNhanRepository.saveAndFlush(hoSo);
        if (khop) {
            boNguoiThanDaLuu(taiKhoan.getId(), hoSo.getId());
        }
        log.info("Gắn hồ sơ bệnh nhân id={} vào tài khoản id={}: {}", hoSo.getId(), taiKhoan.getId(),
                hoSo.getTrangThaiLienKet());
    }

    @Override
    public boolean daBiTuChoi(Long idTaiKhoan, Long idHoSoBenhNhan) {
        return lienKetHoSoBiTuChoiRepository.demTuChoi(idTaiKhoan, idHoSoBenhNhan) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public TrangDuLieu<HoSoChoXacMinhResponse> choXacMinh(int trang, int kichThuoc) {
        return TrangDuLieu.tu(hoSoBenhNhanRepository
                .timTheoTrangThaiLienKet(TrangThaiLienKet.CHO_XAC_MINH, PageRequest.of(trang, kichThuoc))
                .map(this::toChoXacMinh));
    }

    @Override
    @Transactional
    public void duyet(Long idHoSoBenhNhan) {
        HoSoBenhNhan hoSo = layDangChoXacMinh(idHoSoBenhNhan);
        hoSo.setTrangThaiLienKet(TrangThaiLienKet.DA_LIEN_KET);
        boNguoiThanDaLuu(hoSo.getTaiKhoan().getId(), hoSo.getId());
        log.info("Duyệt liên kết hồ sơ bệnh nhân id={} với tài khoản id={}", hoSo.getId(),
                hoSo.getTaiKhoan().getId());
    }

    @Override
    @Transactional
    public void tuChoi(Long idHoSoBenhNhan, String lyDo) {
        HoSoBenhNhan hoSo = layDangChoXacMinh(idHoSoBenhNhan);
        TaiKhoan taiKhoan = hoSo.getTaiKhoan();
        // Ghi nhớ để lần đọc kế tiếp của tài khoản này không đưa hồ sơ trở lại hàng chờ
        lienKetHoSoBiTuChoiRepository.ghiTuChoi(hoSo.getId(), taiKhoan.getId(),
                lyDo == null || lyDo.isBlank() ? null : lyDo.trim(), LocalDateTime.now());
        hoSo.setTaiKhoan(null);
        hoSo.setTrangThaiLienKet(TrangThaiLienKet.CHUA_LIEN_KET);
        log.info("Từ chối liên kết hồ sơ bệnh nhân id={} với tài khoản id={}", hoSo.getId(), taiKhoan.getId());
    }

    private HoSoBenhNhan layDangChoXacMinh(Long idHoSoBenhNhan) {
        HoSoBenhNhan hoSo = hoSoBenhNhanRepository.findByIdForUpdate(idHoSoBenhNhan)
                .orElseThrow(() -> new LoiKhongTimThay("HoSoBenhNhan", idHoSoBenhNhan));
        if (hoSo.getTrangThaiLienKet() != TrangThaiLienKet.CHO_XAC_MINH) {
            throw new LoiNghiepVu(MaLoi.XUNG_DOT_DU_LIEU, "loi.XUNG_DOT_DU_LIEU.hoSoKhongChoXacMinh");
        }
        return hoSo;
    }

    /** Hồ sơ đã là của chính tài khoản thì không còn là "người thân đã lưu" của tài khoản đó. */
    private void boNguoiThanDaLuu(Long idTaiKhoan, Long idHoSoBenhNhan) {
        nguoiThanDaLuuRepository.findByTaiKhoanIdAndHoSoBenhNhanId(idTaiKhoan, idHoSoBenhNhan)
                .ifPresent(nguoiThanDaLuuRepository::delete);
    }

    private HoSoChoXacMinhResponse toChoXacMinh(HoSoBenhNhan hoSo) {
        TaiKhoan taiKhoan = hoSo.getTaiKhoan();
        return new HoSoChoXacMinhResponse(
                new HoSoChoXacMinhResponse.HoSo(hoSo.getId(), hoSo.getHoTen(), hoSo.getNgaySinh(), hoSo.getCccd(),
                        hoSo.getSoDienThoai(), lichHenRepository.countByHoSoBenhNhanId(hoSo.getId())),
                new HoSoChoXacMinhResponse.TaiKhoan(taiKhoan.getId(), taiKhoan.getHoTen(), taiKhoan.getEmail(),
                        taiKhoan.getSoDienThoai(), taiKhoan.getNgaySinh()),
                khopTen(taiKhoan, hoSo),
                // SĐT nào trong danh sách SĐT của hồ sơ cũng tính
                taiKhoan.getSoDienThoai() != null && soDienThoaiHoSoRepository
                        .existsByHoSoBenhNhanIdAndSoDienThoai(hoSo.getId(), taiKhoan.getSoDienThoai()),
                taiKhoan.getNgaySinh() != null && taiKhoan.getNgaySinh().equals(hoSo.getNgaySinh()));
    }

}
