package io.turntabl.tlc.marketdata.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;
import io.turntabl.tlc.marketdata.entities.ExchangeProductId;

@Repository
public interface ExchangeProductRepository extends JpaRepository<ExchangeProductEntity, ExchangeProductId> {

    List<ExchangeProductEntity> findByTicker(String ticker);
}
