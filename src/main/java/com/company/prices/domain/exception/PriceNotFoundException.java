package com.company.prices.domain.exception;

public class PriceNotFoundException extends RuntimeException {

    @java.io.Serial
    private static final long serialVersionUID = 1L;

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
