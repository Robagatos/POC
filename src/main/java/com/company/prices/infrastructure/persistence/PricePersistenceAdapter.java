package com.company.prices.infrastructure.persistence;

import com.company.prices.application.port.out.LoadApplicablePricePort;
import com.company.prices.domain.model.Price;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
public class PricePersistenceAdapter implements LoadApplicablePricePort {

    private final SpringDataPriceRepository springDataPriceRepository;

    /**
     * Crea el adaptador de persistencia para precios.
     *
     * @param springDataPriceRepository repositorio JPA de precios.
     */
    public PricePersistenceAdapter(SpringDataPriceRepository springDataPriceRepository) {
        this.springDataPriceRepository = springDataPriceRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Price> findApplicablePrice(LocalDateTime applicationDate, Long productId, Long brandId) {
        return springDataPriceRepository
                .findByProductIdAndBrandIdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByPriorityDescStartDateDesc(
                        productId,
                        brandId,
                        applicationDate,
                        applicationDate,
                        PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .map(this::toDomain);
    }

    /**
     * Convierte la entidad de persistencia al modelo de dominio.
     *
     * @param entity entidad JPA.
     * @return modelo de dominio Price.
     */
    private Price toDomain(PriceEntity entity) {
        return new Price(
                entity.getBrandId(),
                entity.getProductId(),
                entity.getPriceList(),
                entity.getPriority(),
                entity.getPrice(),
                entity.getCurrency(),
                entity.getStartDate(),
                entity.getEndDate());
    }
}
