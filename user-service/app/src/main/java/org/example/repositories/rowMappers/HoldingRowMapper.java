package org.example.repositories.rowMappers;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.example.dtos.ReadHoldingDTO;
import org.springframework.jdbc.core.RowMapper;

public class HoldingRowMapper implements RowMapper<ReadHoldingDTO> {
    @Override
    public ReadHoldingDTO mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ReadHoldingDTO(
                rs.getString("id"),
                rs.getString("portfolio_id"),
                rs.getString("ticker"),
                rs.getInt("quantity"),
                rs.getBigDecimal("avg_buy_price"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime());
    }
}
