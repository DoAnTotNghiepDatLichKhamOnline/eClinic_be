package iuh.fit.se.eclinic.catalog.dto.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.AnnotatedType;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Giữ {@link CapNhatHoSoCuaToiRequest} (bác sĩ tự sửa) khớp với {@link CapNhatHoSoBacSiRequest} (quản trị viên sửa):
 * cùng tên, cùng kiểu, cùng ràng buộc (kể cả trên từng ý của danh sách), và không bao giờ có trường chứng chỉ hành nghề.
 */
class CapNhatHoSoCuaToiRequestTest {

    /** Chỉ các mục bác sĩ tự sửa được. Thêm 1 trường giấy phép / học vị / chứng chỉ vào bản tự sửa thì test này hỏng. */
    private static final Set<String> TRUONG_TU_SUA = Set.of("phienBan",
            "gioiThieuNgan", "gioiThieuNganEn", "tieuSu", "tieuSuEn", "ngonNguKham",
            "quaTrinhDaoTao", "quaTrinhDaoTaoEn", "quaTrinhCongTac", "quaTrinhCongTacEn",
            "linhVucKhamChua", "linhVucKhamChuaEn", "giaiThuong", "giaiThuongEn",
            "congTrinhNghienCuu", "congTrinhNghienCuuEn");

    private static final Map<String, RecordComponent> QUAN_TRI = theoTen(CapNhatHoSoBacSiRequest.class);

    private static Map<String, RecordComponent> theoTen(Class<?> record) {
        return Arrays.stream(record.getRecordComponents())
                .collect(Collectors.toMap(RecordComponent::getName, Function.identity()));
    }

    private static Set<Annotation> rangBuocCuaTruong(Class<?> record, String ten) throws NoSuchFieldException {
        return Set.of(record.getDeclaredField(ten).getAnnotations());
    }

    private static Set<Annotation> rangBuocCuaMoiY(RecordComponent thanhPhan) {
        AnnotatedType kieu = thanhPhan.getAnnotatedType();
        if (!(kieu instanceof AnnotatedParameterizedType coThamSo)) {
            return Set.of();
        }
        return Set.of(coThamSo.getAnnotatedActualTypeArguments()[0].getAnnotations());
    }

    @Test
    void chiCoCacMucBacSiTuSuaDuoc() {
        assertEquals(TRUONG_TU_SUA, theoTen(CapNhatHoSoCuaToiRequest.class).keySet(),
                "Bản tự sửa chỉ được có các mục của bác sĩ; giấy phép, học vị, chứng chỉ là của quản trị viên");
    }

    @Test
    void moiTruongCoCungKieuVaRangBuocVoiBanQuanTri() throws NoSuchFieldException {
        for (RecordComponent tuSua : CapNhatHoSoCuaToiRequest.class.getRecordComponents()) {
            String ten = tuSua.getName();
            RecordComponent quanTri = QUAN_TRI.get(ten);
            assertNotNull(quanTri, "CapNhatHoSoBacSiRequest thiếu trường " + ten);
            assertEquals(quanTri.getGenericType(), tuSua.getGenericType(), "Khác kiểu: " + ten);
            assertEquals(rangBuocCuaTruong(CapNhatHoSoBacSiRequest.class, ten),
                    rangBuocCuaTruong(CapNhatHoSoCuaToiRequest.class, ten), "Khác ràng buộc: " + ten);
            assertEquals(rangBuocCuaMoiY(quanTri), rangBuocCuaMoiY(tuSua), "Khác ràng buộc của từng ý: " + ten);
        }
    }

    @Test
    void danhSachCoRangBuocTrenTungY() {
        // Bảo đảm phép so sánh ở trên thật sự đọc được ràng buộc kiểu (type-use), không so 2 tập rỗng
        Map<String, RecordComponent> tuSua = theoTen(CapNhatHoSoCuaToiRequest.class);
        assertTrue(rangBuocCuaMoiY(tuSua.get("quaTrinhCongTac")).size() >= 3);
        assertTrue(rangBuocCuaMoiY(tuSua.get("ngonNguKham")).size() >= 2);
    }
}
