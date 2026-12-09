package iuh.fit.se.eclinic.catalog.dto.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.AnnotatedType;
import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Giữ phần hồ sơ của {@link ThemBacSiRequest} khớp với {@link CapNhatHoSoBacSiRequest}: cùng tên, cùng kiểu, cùng
 * ràng buộc (kể cả ràng buộc trên từng ý của danh sách), và {@code hoSoBanDau()} chép đủ mọi trường.
 */
class ThemBacSiRequestTest {

    private static final Map<String, RecordComponent> THEM = theoTen(ThemBacSiRequest.class);

    private static List<RecordComponent> phanHoSo() {
        return Arrays.stream(CapNhatHoSoBacSiRequest.class.getRecordComponents())
                .filter(thanhPhan -> !thanhPhan.getName().equals("phienBan"))
                .toList();
    }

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
    void moiTruongHoSoCoCungKieuVaRangBuoc() throws NoSuchFieldException {
        List<RecordComponent> hoSo = phanHoSo();
        assertEquals(26, hoSo.size(), "Số trường hồ sơ của bản sửa đã đổi: cập nhật cả ThemBacSiRequest");
        for (RecordComponent goc : hoSo) {
            String ten = goc.getName();
            RecordComponent them = THEM.get(ten);
            assertNotNull(them, "ThemBacSiRequest thiếu trường " + ten);
            assertEquals(goc.getGenericType(), them.getGenericType(), "Khác kiểu: " + ten);
            assertEquals(rangBuocCuaTruong(CapNhatHoSoBacSiRequest.class, ten),
                    rangBuocCuaTruong(ThemBacSiRequest.class, ten), "Khác ràng buộc: " + ten);
            assertEquals(rangBuocCuaMoiY(goc), rangBuocCuaMoiY(them), "Khác ràng buộc của từng ý: " + ten);
        }
    }

    @Test
    void danhSachCoRangBuocTrenTungY() {
        // Bảo đảm phép so sánh ở trên thật sự đọc được ràng buộc kiểu (type-use), không so 2 tập rỗng
        assertTrue(rangBuocCuaMoiY(THEM.get("chungChi")).size() >= 3);
        assertTrue(rangBuocCuaMoiY(THEM.get("ngonNguKham")).size() >= 2);
    }

    @Test
    void hoSoBanDauChepDuMoiTruong() throws ReflectiveOperationException {
        RecordComponent[] cacThanhPhan = ThemBacSiRequest.class.getRecordComponents();
        Object[] giaTri = new Object[cacThanhPhan.length];
        Class<?>[] kieu = new Class<?>[cacThanhPhan.length];
        for (int i = 0; i < cacThanhPhan.length; i++) {
            kieu[i] = cacThanhPhan[i].getType();
            giaTri[i] = giaTriRieng(kieu[i], cacThanhPhan[i].getName(), i);
        }
        ThemBacSiRequest yeuCau = ThemBacSiRequest.class.getDeclaredConstructor(kieu).newInstance(giaTri);

        CapNhatHoSoBacSiRequest hoSo = yeuCau.hoSoBanDau();

        assertEquals(1, hoSo.phienBan());
        for (RecordComponent goc : phanHoSo()) {
            Object mongDoi = THEM.get(goc.getName()).getAccessor().invoke(yeuCau);
            assertNotNull(mongDoi);
            assertEquals(mongDoi, goc.getAccessor().invoke(hoSo), "hoSoBanDau() chép sai trường " + goc.getName());
        }
    }

    /** Mỗi trường 1 giá trị khác nhau, để chép nhầm 2 trường cùng kiểu cũng bị phát hiện. */
    private static Object giaTriRieng(Class<?> kieu, String ten, int viTri) {
        if (kieu == String.class) {
            return ten;
        }
        if (kieu == Integer.class) {
            return 2000 + viTri;
        }
        if (kieu == Long.class) {
            return (long) viTri;
        }
        if (kieu == LocalDate.class) {
            return LocalDate.of(2010, 1, 1).plusDays(viTri);
        }
        if (kieu == List.class) {
            return List.of(ten);
        }
        throw new IllegalStateException("Chưa hỗ trợ kiểu " + kieu + " của " + ten);
    }
}
