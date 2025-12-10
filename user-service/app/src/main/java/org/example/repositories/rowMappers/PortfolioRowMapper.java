package org.example.repositories.rowMappers;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.example.dtos.ReadPortfolioDTO;
import org.springframework.jdbc.core.RowMapper;

public class PortfolioRowMapper implements RowMapper<ReadPortfolioDTO> {
    @Override
    public ReadPortfolioDTO mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ReadPortfolioDTO(
                rs.getString("id"),
                rs.getString("user_id"),
                rs.getString("name"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime());
    }
}
