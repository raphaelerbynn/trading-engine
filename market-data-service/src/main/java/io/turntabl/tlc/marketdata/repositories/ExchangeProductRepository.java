package io.turntabl.tlc.marketdata.repositories;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;

@Repository
public interface ExchangeProductRepository extends JpaRepository<ExchangeProductEntity, UUID> {

    List<ExchangeProductEntity> findByTicker(String ticker);
}
