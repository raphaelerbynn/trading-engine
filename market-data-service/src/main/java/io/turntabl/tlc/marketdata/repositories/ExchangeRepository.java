package io.turntabl.tlc.marketdata.repositories;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import io.turntabl.tlc.marketdata.entities.ExchangeEntity;

public interface ExchangeRepository extends JpaRepository<ExchangeEntity, UUID> {
}
