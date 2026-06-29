package com.company.prices.application.port.out;

import com.company.prices.domain.model.Price;
import java.time.LocalDateTime;
import java.util.Optional;

public interface LoadApplicablePricePort {

    /**
     * Busca el precio aplicable para los parametros indicados.
     *
     * @param applicationDate fecha de aplicacion del precio.
     * @param productId       identificador del producto.
     * @param brandId         identificador de la cadena.
     * @return optional con el precio encontrado o vacio si no existe.
     */
    Optional<Price> findApplicablePrice(LocalDateTime applicationDate, Long productId, Long brandId);
}
