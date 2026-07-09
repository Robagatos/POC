package com.company.prices.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.company.prices.application.port.out.LoadApplicablePricePort;
import com.company.prices.domain.exception.PriceNotFoundException;
import com.company.prices.domain.model.Price;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetApplicablePriceServiceTest {

    private static final Long PRODUCT_ID = 35455L;
    private static final Long BRAND_ID = 1L;

    @Mock
    private LoadApplicablePricePort loadApplicablePricePort;

    @InjectMocks
    private GetApplicablePriceService service;

    @Test
    void should_return_price_when_found() {
        LocalDateTime date = LocalDateTime.of(2020, 6, 14, 10, 0);
        Price expected = new Price(
                BRAND_ID, PRODUCT_ID, 1, 0, new BigDecimal("35.50"), "EUR",
                LocalDateTime.of(2020, 6, 14, 0, 0),
                LocalDateTime.of(2020, 12, 31, 23, 59, 59));
        when(loadApplicablePricePort.findApplicablePrice(date, PRODUCT_ID, BRAND_ID))
                .thenReturn(Optional.of(expected));

        Price result = service.getApplicablePrice(date, PRODUCT_ID, BRAND_ID);

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void should_throw_PriceNotFoundException_when_no_price_matches() {
        LocalDateTime date = LocalDateTime.of(2019, 1, 1, 0, 0);
        when(loadApplicablePricePort.findApplicablePrice(date, PRODUCT_ID, BRAND_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getApplicablePrice(date, PRODUCT_ID, BRAND_ID))
                .isInstanceOf(PriceNotFoundException.class)
                .hasMessageContaining(String.valueOf(PRODUCT_ID))
                .hasMessageContaining(String.valueOf(BRAND_ID));
    }
}
