package com.company.prices.application.port.in;

import com.company.prices.domain.model.Price;
import java.time.LocalDateTime;

public interface GetApplicablePriceUseCase {

    /**
     * Obtiene el precio aplicable para una fecha, producto y cadena.
     *
     * @param applicationDate fecha de aplicacion del precio.
     * @param productId       identificador del producto.
     * @param brandId         identificador de la cadena.
     * @return precio aplicable segun reglas de prioridad.
     */
    Price getApplicablePrice(LocalDateTime applicationDate, Long productId, Long brandId);
}
