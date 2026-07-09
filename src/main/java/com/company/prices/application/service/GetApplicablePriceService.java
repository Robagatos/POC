package com.company.prices.application.service;

import com.company.prices.application.port.in.GetApplicablePriceUseCase;
import com.company.prices.application.port.out.LoadApplicablePricePort;
import com.company.prices.domain.exception.PriceNotFoundException;
import com.company.prices.domain.model.Price;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class GetApplicablePriceService implements GetApplicablePriceUseCase {

    private final LoadApplicablePricePort loadApplicablePricePort;

    public GetApplicablePriceService(LoadApplicablePricePort loadApplicablePricePort) {
        this.loadApplicablePricePort = loadApplicablePricePort;
    }

    @Override
    public Price getApplicablePrice(LocalDateTime applicationDate, Long productId, Long brandId) {
        return loadApplicablePricePort
                .findApplicablePrice(applicationDate, productId, brandId)
                .orElseThrow(() -> new PriceNotFoundException(productId, brandId));
    }
}
