package org.example.dtos;

import org.example.models.enums.Role;

public record WriteUserDTO(
        String fullname,
        String email,
        String password,
        Role role) {
}
