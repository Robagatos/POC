package com.company.prices.infrastructure.persistence;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataPriceRepository extends JpaRepository<PriceEntity, Long> {

    /**
     * Busca precios aplicables ordenando por prioridad descendente y fecha de
     * inicio descendente.
     *
     * @param productId            identificador del producto.
     * @param brandId              identificador de la cadena.
     * @param applicationDateStart fecha usada para comparar con startDate.
     * @param applicationDateEnd   fecha usada para comparar con endDate.
     * @param pageable             paginacion para limitar el numero de resultados.
     * @return lista de entidades que cumplen los criterios de busqueda.
     */
    List<PriceEntity> findByProductIdAndBrandIdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByPriorityDescStartDateDesc(
            Long productId,
            Long brandId,
            LocalDateTime applicationDateStart,
            LocalDateTime applicationDateEnd,
            Pageable pageable);
}
