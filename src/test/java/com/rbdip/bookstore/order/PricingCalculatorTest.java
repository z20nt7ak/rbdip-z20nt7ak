package com.rbdip.bookstore.order;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @ParameterizedTest
    @CsvFileSource(resources = "/data/pricing/boundaries.csv", numLinesToSkip = 1)
    void calculatesTotalsForBoundaryAndNegativeCases(String unitPrice, int quantity, String expectedTotal) {
        PricingCalculator.LineItem item = new PricingCalculator.LineItem(new BigDecimal(unitPrice), quantity);
        BigDecimal actualTotal = calculator.calculateOrderTotal(List.of(item), "regular", null);
        assertThat(actualTotal).isEqualTo(new BigDecimal(expectedTotal));
    }

    @ParameterizedTest
    @CsvFileSource(resources = "/data/pricing/customerTypes.csv", numLinesToSkip = 1)
    void calculatesTotalForCustomerType(String customerType, String expectedTotal) {
        PricingCalculator.LineItem item = new PricingCalculator.LineItem(new BigDecimal("100.00"), 1);
        BigDecimal actualTotal = calculator.calculateOrderTotal(List.of(item), customerType, null);

        assertThat(actualTotal).isEqualTo(new BigDecimal(expectedTotal));
    }

    @ParameterizedTest
    @CsvFileSource(resources = "/data/pricing/coupons.csv", numLinesToSkip = 1)
    void calculatesTotalForCoupon(String couponCode, String expectedTotal) {
        PricingCalculator.LineItem item = new PricingCalculator.LineItem(new BigDecimal("100.00"), 1);
        BigDecimal actualTotal = calculator.calculateOrderTotal(List.of(item), "regular", couponCode);

        assertThat(actualTotal).isEqualTo(new BigDecimal(expectedTotal));
    }

    @Test
    void clampsNegativeTotalFromCouponToZero() {
        PricingCalculator.LineItem item = new PricingCalculator.LineItem(new BigDecimal("5.00"), 1);
        BigDecimal actualTotal = calculator.calculateOrderTotal(List.of(item), "regular", "SAVE10");

        assertThat(actualTotal).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void appliesCustomerDiscountBeforeFixedCoupon() {
        PricingCalculator.LineItem item = new PricingCalculator.LineItem(new BigDecimal("100.00"), 1);
        BigDecimal actualTotal = calculator.calculateOrderTotal(List.of(item), "vip", "SAVE10");
        assertThat(actualTotal).isEqualTo(new BigDecimal("80.00"));
    }

    @Test
    void sumsMultipleLinesAndAppliesQuantityDiscountPerLine() {
        List<PricingCalculator.LineItem> items = List.of(
                new PricingCalculator.LineItem(new BigDecimal("10.00"), 11),
                new PricingCalculator.LineItem(new BigDecimal("20.00"), 2));
        BigDecimal total = calculator.calculateOrderTotal(items, "regular", null);
        assertThat(total).isEqualTo(new BigDecimal("144.50"));
    }

    @Test
    void returnsZeroForEmptyOrder() {
        BigDecimal actualTotal = calculator.calculateOrderTotal(List.of(), "regular", null);

        assertThat(actualTotal).isEqualTo(new BigDecimal("0.00"));
    }
}
