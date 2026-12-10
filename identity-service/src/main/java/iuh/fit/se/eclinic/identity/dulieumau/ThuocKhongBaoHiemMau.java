package iuh.fit.se.eclinic.identity.dulieumau;

import java.util.List;

import iuh.fit.se.eclinic.common.enums.DuongDungThuoc;

/**
 * Thuốc ngoài danh mục BHYT (thực phẩm bổ sung, vitamin, sản phẩm da liễu...) để thử lọc BHYT / không BHYT
 * (DOANTOTNGH-42 p5); giá VND / 1 donVi. Mỗi dòng có sẵn bản tiếng Anh, vì {@link DuLieuMauTiengAnh#THUOC} khoá theo tên
 * và sẽ trùng với các tên đã có ({@code Vitamin C}, {@code Vitamin D3}). Tên + hàm lượng không trùng thuốc mẫu khác.
 */
final class ThuocKhongBaoHiemMau {

    record Mau(String ten, String hoatChat, String hamLuong, String dangBaoChe, String dangBaoCheEn,
            DuongDungThuoc duongDung, String donVi, String donViEn, String moTa, String moTaEn, long donGia) {
    }

    static final List<Mau> DANH_SACH = List.of(
            new Mau("Vitamin C", "Acid ascorbic", "1000mg", "Viên sủi", "Effervescent tablet", DuongDungThuoc.UONG,
                    "viên", "tablet", "Bổ sung vitamin C, tăng sức đề kháng", "Vitamin C supplement for immune support",
                    3000),
            new Mau("Vitamin E", "DL-alpha tocopheryl acetat", "400IU", "Viên nang mềm", "Soft capsule",
                    DuongDungThuoc.UONG, "viên", "capsule", "Bổ sung vitamin E, chống oxy hoá",
                    "Antioxidant vitamin E supplement", 1500),
            new Mau("Vitamin 3B", "Thiamin nitrat + Pyridoxin hydroclorid + Cyanocobalamin", "125mg + 125mg + 125mcg",
                    "Viên nén bao phim", "Film-coated tablet", DuongDungThuoc.UONG, "viên", "tablet",
                    "Bổ sung vitamin nhóm B, hỗ trợ đau dây thần kinh, tê bì",
                    "B-vitamin supplement for nerve pain and numbness", 1200),
            new Mau("Calci + Vitamin D3", "Calci carbonat + Cholecalciferol", "1250mg + 400IU", "Viên nén nhai",
                    "Chewable tablet", DuongDungThuoc.UONG, "viên", "tablet",
                    "Bổ sung calci và vitamin D, phòng loãng xương", "Calcium and vitamin D for bone health", 2500),
            new Mau("Sắt fumarat + Acid folic", "Sắt (II) fumarat + Acid folic", "162mg + 0,75mg", "Viên nang mềm",
                    "Soft capsule", DuongDungThuoc.UONG, "viên", "capsule",
                    "Bổ sung sắt và acid folic cho người thiếu máu, phụ nữ mang thai",
                    "Iron and folic acid for anaemia and pregnancy", 1500),
            new Mau("Kẽm gluconat", "Kẽm gluconat", "70mg", "Viên nén", "Tablet", DuongDungThuoc.UONG, "viên",
                    "tablet", "Bổ sung kẽm, hỗ trợ ăn ngon và tăng sức đề kháng",
                    "Zinc supplement for appetite and immunity", 1000),
            new Mau("Magnesi B6", "Magnesi lactat dihydrat + Pyridoxin hydroclorid", "470mg + 5mg",
                    "Viên nén bao phim", "Film-coated tablet", DuongDungThuoc.UONG, "viên", "tablet",
                    "Bổ sung magnesi, giảm mệt mỏi, chuột rút", "Magnesium supplement for fatigue and cramps", 1500),
            new Mau("Omega-3", "Dầu cá (EPA + DHA)", "1000mg", "Viên nang mềm", "Soft capsule", DuongDungThuoc.UONG,
                    "viên", "capsule", "Bổ sung acid béo omega-3, hỗ trợ tim mạch",
                    "Omega-3 fatty acids for heart health", 2500),
            new Mau("Glucosamin", "Glucosamin sulfat", "500mg", "Viên nang cứng", "Capsule", DuongDungThuoc.UONG,
                    "viên", "capsule", "Hỗ trợ giảm đau khớp do thoái hoá",
                    "Supports joint comfort in osteoarthritis", 2000),
            new Mau("Vitamin D3", "Cholecalciferol", "400IU/giọt", "Dung dịch nhỏ giọt uống", "Oral drops",
                    DuongDungThuoc.UONG, "lọ", "bottle", "Bổ sung vitamin D cho trẻ sơ sinh, trẻ nhỏ",
                    "Vitamin D drops for infants and young children", 150000),
            new Mau("Men vi sinh Bacillus clausii", "Bào tử Bacillus clausii", "2 tỷ bào tử/5ml", "Hỗn dịch uống",
                    "Oral suspension", DuongDungThuoc.UONG, "ống", "vial",
                    "Bổ sung lợi khuẩn khi tiêu chảy hoặc đang dùng kháng sinh",
                    "Probiotic for diarrhoea or during antibiotics", 7000),
            new Mau("Men vi sinh Lactobacillus", "Lactobacillus acidophilus", "1 tỷ CFU", "Thuốc bột uống",
                    "Oral powder", DuongDungThuoc.UONG, "gói", "sachet",
                    "Bổ sung lợi khuẩn, cân bằng hệ vi sinh đường ruột", "Probiotic for gut flora balance", 4000),
            new Mau("Siro ho lá thường xuân", "Cao khô lá thường xuân", "35mg/5ml", "Siro", "Syrup",
                    DuongDungThuoc.UONG, "chai", "bottle", "Long đờm, giảm ho do cảm lạnh",
                    "Herbal expectorant for cough with phlegm", 75000),
            new Mau("Viên ngậm sát khuẩn họng", "Amylmetacresol + Alcol 2,4-dichlorobenzyl", "0,6mg + 1,2mg",
                    "Viên ngậm", "Lozenge", DuongDungThuoc.UONG, "viên", "lozenge", "Sát khuẩn, giảm đau rát họng",
                    "Antiseptic lozenge for sore throat", 1500),
            new Mau("Nước muối sinh lý", "Natri clorid", "0,9%", "Dung dịch nhỏ mắt, mũi", "Eye and nose drops",
                    DuongDungThuoc.NHO_MUI, "lọ", "bottle", "Vệ sinh mắt, mũi hằng ngày", "Daily eye and nose rinse",
                    3000),
            new Mau("Xịt mũi nước biển", "Nước biển đẳng trương", "0,9%", "Dung dịch xịt mũi", "Nasal spray",
                    DuongDungThuoc.NHO_MUI, "chai", "bottle", "Làm sạch, thông thoáng mũi",
                    "Cleans and clears the nose", 85000),
            new Mau("Natri hyaluronat", "Natri hyaluronat", "0,1%", "Thuốc nhỏ mắt", "Eye drops",
                    DuongDungThuoc.NHO_MAT, "lọ", "bottle", "Nước mắt nhân tạo, giảm khô mắt",
                    "Artificial tears for dry eyes", 60000),
            new Mau("Urea", "Urea", "10%", "Kem bôi da", "Cream", DuongDungThuoc.BOI_NGOAI_DA, "tuýp", "tube",
                    "Dưỡng ẩm, làm mềm da khô, bong vảy", "Moisturises dry, scaly skin", 65000),
            new Mau("Benzoyl peroxid", "Benzoyl peroxid", "5%", "Gel bôi da", "Gel", DuongDungThuoc.BOI_NGOAI_DA,
                    "tuýp", "tube", "Trị mụn trứng cá mức độ nhẹ và vừa", "Treats mild to moderate acne", 70000),
            new Mau("Adapalen", "Adapalen", "0,1%", "Gel bôi da", "Gel", DuongDungThuoc.BOI_NGOAI_DA, "tuýp", "tube",
                    "Trị mụn, làm thông thoáng lỗ chân lông", "Acne gel that unclogs pores", 120000),
            new Mau("Kem chống nắng phổ rộng", "Kẽm oxid + Titan dioxid", "SPF 50", "Kem bôi da", "Cream",
                    DuongDungThuoc.BOI_NGOAI_DA, "tuýp", "tube", "Chống nắng UVA/UVB, dùng cho da đang điều trị",
                    "Broad-spectrum UVA/UVB sunscreen", 180000),
            new Mau("Gel trị sẹo", "Cao hành tây + Heparin natri + Allantoin", "10% + 50IU/g + 1%", "Gel bôi da",
                    "Gel", DuongDungThuoc.BOI_NGOAI_DA, "tuýp", "tube", "Làm mềm, mờ sẹo lồi, sẹo phì đại",
                    "Softens and fades raised scars", 150000),
            new Mau("Kẽm oxid", "Kẽm oxid", "10%", "Kem bôi da", "Cream", DuongDungThuoc.BOI_NGOAI_DA, "tuýp",
                    "tube", "Làm dịu da, phòng hăm tã", "Soothes skin, prevents nappy rash", 25000),
            new Mau("Ketoconazol", "Ketoconazol", "2%", "Dầu gội", "Shampoo", DuongDungThuoc.BOI_NGOAI_DA, "chai",
                    "bottle", "Trị gàu, viêm da dầu ở da đầu",
                    "Treats dandruff and scalp seborrhoeic dermatitis", 95000),
            new Mau("Dexpanthenol", "Dexpanthenol", "5%", "Kem bôi da", "Cream", DuongDungThuoc.BOI_NGOAI_DA, "tuýp",
                    "tube", "Phục hồi da khô nứt, trầy xước nhẹ", "Repairs dry, cracked or lightly grazed skin",
                    85000),
            new Mau("Calamin", "Calamin + Kẽm oxid", "8% + 8%", "Hỗn dịch dùng ngoài", "Lotion",
                    DuongDungThuoc.BOI_NGOAI_DA, "chai", "bottle", "Làm dịu ngứa do côn trùng đốt, rôm sảy",
                    "Soothes insect bites and prickly heat", 30000),
            new Mau("Melatonin", "Melatonin", "3mg", "Viên nén", "Tablet", DuongDungThuoc.UONG, "viên", "tablet",
                    "Hỗ trợ giấc ngủ, điều chỉnh nhịp sinh học", "Sleep aid that helps reset the body clock", 3000),
            new Mau("Cao bạch quả", "Cao khô lá bạch quả (Ginkgo biloba)", "120mg", "Viên nén bao phim",
                    "Film-coated tablet", DuongDungThuoc.UONG, "viên", "tablet",
                    "Hỗ trợ tuần hoàn não, giảm hoa mắt chóng mặt", "Supports brain circulation, eases dizziness",
                    2500),
            new Mau("Simethicon", "Simethicon", "80mg", "Viên nhai", "Chewable tablet", DuongDungThuoc.UONG, "viên",
                    "tablet", "Giảm đầy hơi, chướng bụng", "Relieves bloating and wind", 1000),
            new Mau("Biotin", "Biotin", "5mg", "Viên nén", "Tablet", DuongDungThuoc.UONG, "viên", "tablet",
                    "Hỗ trợ tóc, móng chắc khoẻ", "Supports healthy hair and nails", 2000));

    private ThuocKhongBaoHiemMau() {
    }
}
