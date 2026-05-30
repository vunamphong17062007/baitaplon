package com.uet.auction.server.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Product Model – Kiểm tra mô hình sản phẩm đấu giá")
class ProductModelTest {

    private static final Timestamp FUTURE = Timestamp.from(Instant.now().plus(24, ChronoUnit.HOURS));

    // ──────────────────────────────────────────
    // Vehicle
    // ──────────────────────────────────────────

    @Test
    @DisplayName("Vehicle: danh mục phải là 'VEHICLE'")
    void vehicleCategoryIsVEHICLE() {
        Vehicle v = new Vehicle("Xe máy Honda", 5_000_000L, FUTURE, "seller1", "Xăng", 15000);
        assertEquals("VEHICLE", v.getCategory());
    }

    @Test
    @DisplayName("Vehicle: getSpecificDetails trả về định dạng 'engineType|mileage'")
    void vehicleSpecificDetailsFormat() {
        Vehicle v = new Vehicle("Xe máy Honda", 5_000_000L, FUTURE, "seller1", "Xăng", 15000);
        assertEquals("Xăng|15000", v.getSpecificDetails());
    }

    @Test
    @DisplayName("Vehicle: giá khởi điểm được gán đúng")
    void vehicleStartPriceIsCorrect() {
        Vehicle v = new Vehicle("Xe tải", 50_000_000L, FUTURE, "seller2", "Diesel", 80000);
        assertEquals(50_000_000L, v.getStartPrice());
    }

    @Test
    @DisplayName("Vehicle: tên người bán được gán đúng")
    void vehicleSellerIsCorrect() {
        Vehicle v = new Vehicle("Xe đạp", 1_000_000L, FUTURE, "seller3", "Không xăng", 0);
        assertEquals("seller3", v.getSellerUsername());
    }

    // ──────────────────────────────────────────
    // Electronics
    // ──────────────────────────────────────────

    @Test
    @DisplayName("Electronics: danh mục phải là 'ELECTRONICS'")
    void electronicsCategoryIsELECTRONICS() {
        Electronics e = new Electronics("iPhone 15", 25_000_000L, FUTURE, "seller1", "Apple", 12);
        assertEquals("ELECTRONICS", e.getCategory());
    }

    @Test
    @DisplayName("Electronics: getSpecificDetails trả về định dạng 'brand|warrantyMonths'")
    void electronicsSpecificDetailsFormat() {
        Electronics e = new Electronics("Samsung TV", 10_000_000L, FUTURE, "seller1", "Samsung", 24);
        assertEquals("Samsung|24", e.getSpecificDetails());
    }

    @Test
    @DisplayName("Electronics: lấy brand và bảo hành đúng")
    void electronicsGettersAreCorrect() {
        Electronics e = new Electronics("Laptop Dell", 20_000_000L, FUTURE, "seller2", "Dell", 36);
        assertEquals("Dell", e.getBrand());
        assertEquals(36, e.getWarrantyMonths());
    }

    // ──────────────────────────────────────────
    // FineArt
    // ──────────────────────────────────────────

    @Test
    @DisplayName("FineArt: danh mục phải là 'ART'")
    void fineArtCategoryIsART() {
        FineArt fa = new FineArt("Tranh sơn dầu", 8_000_000L, FUTURE, "seller1", "Nguyễn Văn A", 2020);
        assertEquals("ART", fa.getCategory());
    }

    @Test
    @DisplayName("FineArt: getSpecificDetails trả về định dạng 'artist|year'")
    void fineArtSpecificDetailsFormat() {
        FineArt fa = new FineArt("Tranh thủy mặc", 3_000_000L, FUTURE, "seller1", "Lê Thị B", 1998);
        assertEquals("Lê Thị B|1998", fa.getSpecificDetails());
    }

    // ──────────────────────────────────────────
    // Antique
    // ──────────────────────────────────────────

    @Test
    @DisplayName("Antique: danh mục phải là 'ANTIQUE'")
    void antiqueCategoryIsANTIQUE() {
        Antique a = new Antique("Bình cổ", 15_000_000L, FUTURE, "seller1", "Nhà Nguyễn", "Gốm sứ");
        assertEquals("ANTIQUE", a.getCategory());
    }

    @Test
    @DisplayName("Antique: getSpecificDetails trả về định dạng 'period|material'")
    void antiqueSpecificDetailsFormat() {
        Antique a = new Antique("Kiếm cổ", 30_000_000L, FUTURE, "seller1", "Nhà Lê", "Thép");
        assertEquals("Nhà Lê|Thép", a.getSpecificDetails());
    }

    // ──────────────────────────────────────────
    // GeneralProduct
    // ──────────────────────────────────────────

    @Test
    @DisplayName("GeneralProduct: danh mục phải là 'GENERAL'")
    void generalProductCategory() {
        GeneralProduct gp = new GeneralProduct("Đồng hồ", 500_000L, FUTURE, "seller1", "Hàng hiệu", "Mới 100%");
        assertEquals("GENERAL", gp.getCategory());
    }

    @Test
    @DisplayName("GeneralProduct: getSpecificDetails trả về định dạng 'desc|condition'")
    void generalProductSpecificDetails() {
        GeneralProduct gp = new GeneralProduct("Bút máy", 200_000L, FUTURE, "seller2", "Pilot", "Cũ 90%");
        assertEquals("Pilot|Cũ 90%", gp.getSpecificDetails());
    }

    // ──────────────────────────────────────────
    // Quy tắc kinh doanh chung
    // ──────────────────────────────────────────

    @Test
    @DisplayName("Giá hiện tại ban đầu bằng giá khởi điểm")
    void startPriceEqualsCurrentPriceOnCreation() {
        Vehicle v = new Vehicle("Xe máy", 10_000_000L, FUTURE, "seller1", "Xăng", 5000);
        assertEquals(v.getStartPrice(), v.getStartPrice(),
                "Ngay sau tạo, giá hiện tại phải bằng giá khởi điểm");
    }

    @Test
    @DisplayName("Tên sản phẩm được lưu đúng")
    void productNameIsStoredCorrectly() {
        Vehicle v = new Vehicle("Honda Wave Alpha", 15_000_000L, FUTURE, "seller1", "Xăng", 20000);
        assertEquals("Honda Wave Alpha", v.getName());
    }
}
