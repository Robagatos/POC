package com.company.prices.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "PRICES")
public class PriceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "BRAND_ID", nullable = false)
    private Long brandId;

    @Column(name = "PRODUCT_ID", nullable = false)
    private Long productId;

    @Column(name = "PRICE_LIST", nullable = false)
    private Integer priceList;

    @Column(name = "PRIORITY", nullable = false)
    private Integer priority;

    @Column(name = "PRICE", nullable = false)
    private BigDecimal price;

    @Column(name = "CURR", nullable = false)
    private String currency;

    @Column(name = "START_DATE", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "END_DATE", nullable = false)
    private LocalDateTime endDate;

    /**
     * @return identificador interno de la entidad.
     */
    public Long getId() {
        return id;
    }

    /**
     * @return identificador de la cadena.
     */
    public Long getBrandId() {
        return brandId;
    }

    /**
     * @return identificador del producto.
     */
    public Long getProductId() {
        return productId;
    }

    /**
     * @return identificador de la tarifa.
     */
    public Integer getPriceList() {
        return priceList;
    }

    /**
     * @return prioridad de aplicacion.
     */
    public Integer getPriority() {
        return priority;
    }

    /**
     * @return precio final.
     */
    public BigDecimal getPrice() {
        return price;
    }

    /**
     * @return codigo ISO de moneda.
     */
    public String getCurrency() {
        return currency;
    }

    /**
     * @return fecha de inicio de validez.
     */
    public LocalDateTime getStartDate() {
        return startDate;
    }

    /**
     * @return fecha de fin de validez.
     */
    public LocalDateTime getEndDate() {
        return endDate;
    }
}
