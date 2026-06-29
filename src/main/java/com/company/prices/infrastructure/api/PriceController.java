package com.company.prices.infrastructure.api;

import com.company.prices.application.port.in.GetApplicablePriceUseCase;
import com.company.prices.domain.model.Price;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PriceController {

    private final GetApplicablePriceUseCase getApplicablePriceUseCase;

    /**
     * Crea el controlador REST de consulta de precios.
     *
     * @param getApplicablePriceUseCase caso de uso de consulta de precio aplicable.
     */
    public PriceController(GetApplicablePriceUseCase getApplicablePriceUseCase) {
        this.getApplicablePriceUseCase = getApplicablePriceUseCase;
    }

    /**
     * Endpoint GET para obtener el precio aplicable.
     *
     * @param date      fecha de aplicacion en formato ISO-8601.
     * @param productId identificador del producto.
     * @param brandId   identificador de la cadena.
     * @return respuesta con la tarifa y precio aplicables.
     */
    @GetMapping(value = "/prices", produces = MediaType.APPLICATION_JSON_VALUE)
    public PriceResponse getPrice(
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime date,
            @RequestParam("productId") Long productId,
            @RequestParam("brandId") Long brandId) {
        Price price = getApplicablePriceUseCase.getApplicablePrice(date, productId, brandId);
        return new PriceResponse(
                price.productId(),
                price.brandId(),
                price.priceList(),
                price.startDate(),
                price.endDate(),
                price.price(),
                price.currency());
    }
}
