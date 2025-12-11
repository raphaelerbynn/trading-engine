package org.example.repositories.rowMappers;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import org.example.dtos.ReadUserDTO;
import org.example.models.enums.Role;
import org.springframework.jdbc.core.RowMapper;

public class UserRowMapper implements RowMapper<ReadUserDTO> {
    @Override
    public ReadUserDTO mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ReadUserDTO(
                (UUID) rs.getObject("id"),
                rs.getString("fullname"),
                rs.getString("email"),
                Role.valueOf(rs.getString("role")));
    }
}
