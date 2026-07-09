package com.company.prices.infrastructure.persistence;

import com.company.prices.application.port.out.LoadApplicablePricePort;
import com.company.prices.domain.model.Price;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class PricePersistenceAdapter implements LoadApplicablePricePort {

    private final SpringDataPriceRepository springDataPriceRepository;

    public PricePersistenceAdapter(SpringDataPriceRepository springDataPriceRepository) {
        this.springDataPriceRepository = springDataPriceRepository;
    }

    @Override
    public Optional<Price> findApplicablePrice(LocalDateTime applicationDate, Long productId, Long brandId) {
        return springDataPriceRepository
                .findTopApplicablePrice(productId, brandId, applicationDate)
                .map(this::toDomain);
    }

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
