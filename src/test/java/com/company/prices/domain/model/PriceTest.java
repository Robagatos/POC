package com.company.prices.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class PriceTest {

    private static final LocalDateTime START = LocalDateTime.of(2020, 6, 14, 0, 0);
    private static final LocalDateTime END = LocalDateTime.of(2020, 12, 31, 23, 59, 59);

    @Test
    void should_hold_all_fields_correctly() {
        Price price = new Price(1L, 35455L, 1, 0, new BigDecimal("35.50"), "EUR", START, END);

        assertThat(price.brandId()).isEqualTo(1L);
        assertThat(price.productId()).isEqualTo(35455L);
        assertThat(price.priceList()).isEqualTo(1);
        assertThat(price.priority()).isZero();
        assertThat(price.price()).isEqualByComparingTo("35.50");
        assertThat(price.currency()).isEqualTo("EUR");
        assertThat(price.startDate()).isEqualTo(START);
        assertThat(price.endDate()).isEqualTo(END);
    }

    @Test
    void should_be_equal_when_same_values() {
        Price p1 = new Price(1L, 35455L, 1, 0, new BigDecimal("35.50"), "EUR", START, END);
        Price p2 = new Price(1L, 35455L, 1, 0, new BigDecimal("35.50"), "EUR", START, END);

        assertThat(p1).isEqualTo(p2).hasSameHashCodeAs(p2);
    }

    @Test
    void should_differ_when_price_list_differs() {
        Price p1 = new Price(1L, 35455L, 1, 0, new BigDecimal("35.50"), "EUR", START, END);
        Price p2 = new Price(1L, 35455L, 2, 1, new BigDecimal("25.45"), "EUR", START, END);

        assertThat(p1).isNotEqualTo(p2);
    }
}
