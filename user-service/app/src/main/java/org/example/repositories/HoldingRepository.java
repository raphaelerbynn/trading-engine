package org.example.repositories;

import java.util.List;

import org.example.dtos.ReadHoldingDTO;
import org.example.exceptions.HoldingNotCreatedException;
import org.example.exceptions.HoldingNotDeletedException;
import org.example.exceptions.HoldingNotUpdatedException;
import org.example.models.Holding;
import org.example.repositories.rowMappers.HoldingRowMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class HoldingRepository {
    @Autowired
    private JdbcTemplate jdbc;
    private final HoldingRowMapper rowMapper = new HoldingRowMapper();
    private final Logger log = LoggerFactory.getLogger(HoldingRepository.class);

    public List<ReadHoldingDTO> findAll() {
        String sql = "SELECT id, portfolio_id, ticker, quantity, avg_buy_price, created_at, updated_at FROM holdings WHERE deleted_at IS NULL";
        return jdbc.query(sql, rowMapper);
    }

    public List<ReadHoldingDTO> findById(String id) {
        String sql = "SELECT id, portfolio_id, ticker, quantity, avg_buy_price, created_at, updated_at FROM holdings WHERE id = ? AND deleted_at IS NULL";
        return jdbc.query(sql, rowMapper, id);
    }

    public List<ReadHoldingDTO> findByPortfolioId(String portfolioId) {
        String sql = "SELECT id, portfolio_id, ticker, quantity, avg_buy_price, created_at, updated_at FROM holdings WHERE portfolio_id = ? AND deleted_at IS NULL";
        return jdbc.query(sql, rowMapper, portfolioId);
    }

    public List<ReadHoldingDTO> findByTicker(String ticker) {
        String sql = "SELECT id, portfolio_id, ticker, quantity, avg_buy_price, created_at, updated_at FROM holdings WHERE ticker = ? AND deleted_at IS NULL";
        return jdbc.query(sql, rowMapper, ticker);
    }

    public boolean save(Holding holding) throws HoldingNotCreatedException {
        String sql = """
                INSERT INTO holdings (id, portfolio_id, ticker, quantity, avg_buy_price, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try {
            int rowsAffected = jdbc.update(sql,
                    holding.getId(),
                    holding.getPortfolioId(),
                    holding.getTicker(),
                    holding.getQuantity(),
                    holding.getAvgBuyPrice(),
                    holding.getCreatedAt(),
                    holding.getUpdatedAt());
            return rowsAffected > 0;
        } catch (DataAccessException err) {
            log.error("Failed to save holding: " + err.getMessage());
            throw new HoldingNotCreatedException("Cannot save holding");
        }
    }

    public boolean update(String id, Integer quantity, java.math.BigDecimal avgBuyPrice)
            throws HoldingNotUpdatedException {
        String sql = "UPDATE holdings SET quantity = ?, avg_buy_price = ? WHERE id = ? AND deleted_at IS NULL";
        try {
            int rowsAffected = jdbc.update(sql, quantity, avgBuyPrice, id);
            return rowsAffected > 0;
        } catch (DataAccessException err) {
            log.error("Failed to update holding: " + err.getMessage());
            throw new HoldingNotUpdatedException("Cannot update holding");
        }
    }

    public boolean softDelete(String id) throws HoldingNotDeletedException {
        String sql = "UPDATE holdings SET deleted_at = NOW() WHERE id = ? AND deleted_at IS NULL";
        try {
            int rowsAffected = jdbc.update(sql, id);
            return rowsAffected > 0;
        } catch (DataAccessException err) {
            log.error("Failed to delete holding: " + err.getMessage());
            throw new HoldingNotDeletedException("Cannot delete holding");
        }
    }
}
