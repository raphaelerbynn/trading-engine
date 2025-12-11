package org.example.repositories;

import java.util.List;

import org.example.dtos.ReadUserDTO;
import org.example.dtos.UserLoginResponseDTO;
import org.example.exceptions.UserNotCreatedException;
import org.example.exceptions.UserNotFoundException;
import org.example.models.User;
import org.example.repositories.rowMappers.UserRowMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {
    @Autowired
    private JdbcTemplate jdbc;
    private final UserRowMapper rowMapper = new UserRowMapper();
    private final Logger log = LoggerFactory.getLogger(UserRepository.class);

    public List<ReadUserDTO> findByEmail(String email) {
        return jdbc.query("SELECT id, fullname, email, role FROM users WHERE email = ?", this.rowMapper,
                email);
    }

    public List<ReadUserDTO> findById(String id) throws UserNotFoundException {
        return jdbc.query("SELECT id, fullname, email, role FROM users WHERE id = ?", this.rowMapper, id);
    }

    public boolean save(User user) throws UserNotCreatedException {
        String sql = """
                INSERT INTO users (id, fullname, email, password_hash, role, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?::varchar, ?, ?)
                ON CONFLICT (email) DO NOTHING
                """;

        try {
            int rows = jdbc.update(sql,
                    user.getId(),
                    user.getFullname(),
                    user.getEmail(),
                    user.getPasswordHash(),
                    user.getRole().name(),
                    user.getCreatedAt(),
                    user.getUpdatedAt());
            return rows > 0;
        } catch (Exception e) {
            log.error("Failed to save user: {}", e.getMessage());
            throw new UserNotCreatedException("Failed to create user");
        }
    }

    public UserLoginResponseDTO checkPassword(String email) throws UserNotFoundException {
        try {
            String hash = jdbc.queryForObject(
                    "SELECT password_hash FROM users WHERE email = ?", String.class, email);
            String role = jdbc.queryForObject(
                    "SELECT role FROM users WHERE email = ?", String.class, email);

            return new UserLoginResponseDTO(email, hash, role);
        } catch (EmptyResultDataAccessException err) {
            throw new UserNotFoundException("User does not exist");
        }
    }
}
