package com.company.prices.domain.exception;

public class PriceNotFoundException extends RuntimeException {

    /**
     * Crea la excepcion cuando no existe precio aplicable.
     *
     * @param productId identificador del producto consultado.
     * @param brandId   identificador de la cadena consultada.
     */
    public PriceNotFoundException(Long productId, Long brandId) {
        super("No hay precio aplicable para productId=%d y brandId=%d".formatted(productId, brandId));
    }
}
