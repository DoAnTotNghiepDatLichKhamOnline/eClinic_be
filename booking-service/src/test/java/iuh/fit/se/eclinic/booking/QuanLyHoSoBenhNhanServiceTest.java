package iuh.fit.se.eclinic.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;

import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.service.KetQuaGop;
import iuh.fit.se.eclinic.booking.service.KetQuaSuaHoSo;
import iuh.fit.se.eclinic.booking.service.QuanLyHoSoBenhNhanService;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.testsupport.MySqlTestcontainersConfiguration;
import iuh.fit.se.eclinic.common.testsupport.TestFixtures;
import jakarta.persistence.EntityManager;

/** Sửa số CCCD của hồ sơ bệnh nhân: điền lần đầu, sửa số đã có, và không bao giờ tự gộp khi sửa. */
@SpringBootTest
@Import(MySqlTestcontainersConfiguration.class)
class QuanLyHoSoBenhNhanServiceTest {

    private static final Long ID_NGUOI_SUA = 1L;

    @Autowired QuanLyHoSoBenhNhanService quanLyHoSoBenhNhanService;
    @Autowired HoSoBenhNhanRepository hoSoBenhNhanRepository;
    @Autowired EntityManager entityManager;
    @Autowired PlatformTransactionManager transactionManager;

    TestFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new TestFixtures(entityManager, transactionManager);
    }

    @Test
    void correctingAnExistingCccdToAnUnusedNumber_updatesIt() {
        HoSoBenhNhan hoSo = fixtures.taoHoSoBenhNhan(TestFixtures.cccdNgauNhien());
        String cccdMoi = TestFixtures.cccdNgauNhien();

        KetQuaSuaHoSo ketQua = quanLyHoSoBenhNhanService.sua(hoSo.getId(), yeuCau(cccdMoi), ID_NGUOI_SUA,
                LoaiNguoiThucHien.BAC_SI, null);

        assertThat(ketQua.idHoSoBenhNhan()).isEqualTo(hoSo.getId());
        assertThat(ketQua.ketQuaGop()).isEqualTo(KetQuaGop.KHONG_GOP);
        assertThat(hoSoBenhNhanRepository.findById(hoSo.getId()).orElseThrow().getCccd()).isEqualTo(cccdMoi);
    }

    @Test
    void correctingAnExistingCccdToANumberHeldByAnotherRecord_isRefusedAndNeverMerges() {
        String cccdCu = TestFixtures.cccdNgauNhien();
        HoSoBenhNhan hoSo = fixtures.taoHoSoBenhNhan(cccdCu);
        HoSoBenhNhan khac = fixtures.taoHoSoBenhNhan(TestFixtures.cccdNgauNhien());

        assertThatThrownBy(() -> quanLyHoSoBenhNhanService.sua(hoSo.getId(), yeuCau(khac.getCccd()), ID_NGUOI_SUA,
                LoaiNguoiThucHien.QUAN_TRI_VIEN, null))
                .isInstanceOf(LoiNghiepVu.class)
                .extracting(loi -> ((LoiNghiepVu) loi).getMaLoi())
                .isEqualTo(MaLoi.CCCD_DA_CO_HO_SO);

        assertThat(hoSoBenhNhanRepository.findById(hoSo.getId()).orElseThrow().getCccd()).isEqualTo(cccdCu);
        assertThat(hoSoBenhNhanRepository.findById(khac.getId())).isPresent();
    }

    @Test
    void firstFillOfAnUnusedCccd_stillSetsIt() {
        HoSoBenhNhan hoSo = fixtures.taoHoSoBenhNhan(null);
        String cccd = TestFixtures.cccdNgauNhien();

        KetQuaSuaHoSo ketQua = quanLyHoSoBenhNhanService.sua(hoSo.getId(), yeuCau(cccd), ID_NGUOI_SUA,
                LoaiNguoiThucHien.BAC_SI, null);

        assertThat(ketQua.ketQuaGop()).isEqualTo(KetQuaGop.KHONG_GOP);
        assertThat(hoSoBenhNhanRepository.findById(hoSo.getId()).orElseThrow().getCccd()).isEqualTo(cccd);
    }

    private static SuaHoSoBenhNhanRequest yeuCau(String cccd) {
        return new SuaHoSoBenhNhanRequest("Nguyễn Văn Thử", LocalDate.of(1990, 1, 1), null, "0900000000", cccd,
                null, null, null);
    }

}
