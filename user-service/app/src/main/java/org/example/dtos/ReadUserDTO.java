package org.example.dtos;

import java.util.UUID;

import org.example.models.enums.Role;

public record ReadUserDTO(
        UUID id,
        String fullname,
        String email,
        Role role) {
}
