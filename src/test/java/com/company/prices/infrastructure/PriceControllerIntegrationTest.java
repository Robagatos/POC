package com.company.prices.infrastructure;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PriceControllerIntegrationTest {

    private static final String PRODUCT_ID = "35455";
    private static final String BRAND_ID   = "1";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Caso 1: 14-06 10:00 -> tarifa 1, precio 35.50")
    void should_return_price_list_1_at_2020_06_14_10_00() throws Exception {
        assertApplicablePrice("2020-06-14T10:00:00", 1, 35.50,
                "2020-06-14T00:00:00", "2020-12-31T23:59:59");
    }

    @Test
    @DisplayName("Caso 2: 14-06 16:00 -> tarifa 2, precio 25.45")
    void should_return_price_list_2_at_2020_06_14_16_00() throws Exception {
        assertApplicablePrice("2020-06-14T16:00:00", 2, 25.45,
                "2020-06-14T15:00:00", "2020-06-14T18:30:00");
    }

    @Test
    @DisplayName("Caso 3: 14-06 21:00 -> tarifa 1, precio 35.50")
    void should_return_price_list_1_at_2020_06_14_21_00() throws Exception {
        assertApplicablePrice("2020-06-14T21:00:00", 1, 35.50,
                "2020-06-14T00:00:00", "2020-12-31T23:59:59");
    }

    @Test
    @DisplayName("Caso 4: 15-06 10:00 -> tarifa 3, precio 30.50")
    void should_return_price_list_3_at_2020_06_15_10_00() throws Exception {
        assertApplicablePrice("2020-06-15T10:00:00", 3, 30.50,
                "2020-06-15T00:00:00", "2020-06-15T11:00:00");
    }

    @Test
    @DisplayName("Caso 5: 16-06 21:00 -> tarifa 4, precio 38.95")
    void should_return_price_list_4_at_2020_06_16_21_00() throws Exception {
        assertApplicablePrice("2020-06-16T21:00:00", 4, 38.95,
                "2020-06-15T16:00:00", "2020-12-31T23:59:59");
    }

    @Test
    @DisplayName("Caso extra: sin precio aplicable -> 404")
    void should_return_404_when_no_price_is_applicable() throws Exception {
        mockMvc.perform(get("/api/prices")
                .param("date", "2019-06-14T10:00:00")
                .param("productId", PRODUCT_ID)
                .param("brandId", BRAND_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Caso extra: fecha con formato invalido -> 400")
    void should_return_400_when_date_format_is_invalid() throws Exception {
        mockMvc.perform(get("/api/prices")
                .param("date", "fecha-invalida")
                .param("productId", PRODUCT_ID)
                .param("brandId", BRAND_ID))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Caso extra: parametro obligatorio ausente -> 400")
    void should_return_400_when_required_param_is_missing() throws Exception {
        mockMvc.perform(get("/api/prices")
                .param("productId", PRODUCT_ID)
                .param("brandId", BRAND_ID))
                .andExpect(status().isBadRequest());
    }

    private void assertApplicablePrice(String date, int expectedPriceList, double expectedPrice,
            String expectedStartDate, String expectedEndDate) throws Exception {
        mockMvc.perform(get("/api/prices")
                .param("date", date)
                .param("productId", PRODUCT_ID)
                .param("brandId", BRAND_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(35455))
                .andExpect(jsonPath("$.brandId").value(1))
                .andExpect(jsonPath("$.priceList").value(expectedPriceList))
                .andExpect(jsonPath("$.startDate").value(expectedStartDate))
                .andExpect(jsonPath("$.endDate").value(expectedEndDate))
                .andExpect(jsonPath("$.price").value(expectedPrice))
                .andExpect(jsonPath("$.currency").value("EUR"));
    }
}
