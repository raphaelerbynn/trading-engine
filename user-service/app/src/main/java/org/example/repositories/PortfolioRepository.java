package org.example.repositories;

import java.util.List;

import org.example.dtos.ReadPortfolioDTO;
import org.example.exceptions.PortfolioNotCreatedException;
import org.example.exceptions.PortfolioNotDeletedException;
import org.example.exceptions.PortfolioNotUpdatedException;
import org.example.models.Portfolio;
import org.example.repositories.rowMappers.PortfolioRowMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PortfolioRepository {
    @Autowired
    private JdbcTemplate jdbc;
    private final PortfolioRowMapper rowMapper = new PortfolioRowMapper();
    private final Logger log = LoggerFactory.getLogger(PortfolioRepository.class);

    public List<ReadPortfolioDTO> findAll() {
        String sql = "SELECT id, user_id, name, created_at, updated_at FROM portfolios WHERE deleted_at IS NULL";
        return jdbc.query(sql, rowMapper);
    }

    public List<ReadPortfolioDTO> findById(String id) {
        String sql = "SELECT id, user_id, name, created_at, updated_at FROM portfolios WHERE id = ? AND deleted_at IS NULL";
        return jdbc.query(sql, rowMapper, id);
    }

    public List<ReadPortfolioDTO> findByUserId(String userId) {
        String sql = "SELECT id, user_id, name, created_at, updated_at FROM portfolios WHERE user_id = ? AND deleted_at IS NULL";
        return jdbc.query(sql, rowMapper, userId);
    }

    public boolean save(Portfolio portfolio) throws PortfolioNotCreatedException {
        String sql = """
                INSERT INTO portfolios (id, user_id, name, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try {
            int rowsAffected = jdbc.update(sql,
                    portfolio.getId(),
                    portfolio.getUserId(),
                    portfolio.getName(),
                    portfolio.getCreatedAt(),
                    portfolio.getUpdatedAt());
            return rowsAffected > 0;
        } catch (DataAccessException err) {
            log.error("Failed to save portfolio: " + err.getMessage());
            throw new PortfolioNotCreatedException("Cannot save portfolio");
        }
    }

    public boolean update(String id, String name) throws PortfolioNotUpdatedException {
        String sql = "UPDATE portfolios SET name = ? WHERE id = ? AND deleted_at IS NULL";
        try {
            int rowsAffected = jdbc.update(sql, name, id);
            return rowsAffected > 0;
        } catch (DataAccessException err) {
            log.error("Failed to update portfolio: " + err.getMessage());
            throw new PortfolioNotUpdatedException("Cannot update portfolio");
        }
    }

    public boolean softDelete(String id) throws PortfolioNotDeletedException {
        String sql = "UPDATE portfolios SET deleted_at = NOW() WHERE id = ? AND deleted_at IS NULL";
        try {
            int rowsAffected = jdbc.update(sql, id);
            return rowsAffected > 0;
        } catch (DataAccessException err) {
            log.error("Failed to delete portfolio: " + err.getMessage());
            throw new PortfolioNotDeletedException("Cannot delete portfolio");
        }
    }
}
