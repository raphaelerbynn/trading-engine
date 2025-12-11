package org.example.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PasswordService {
    private final PasswordEncoder passwordEncoder;

    public PasswordService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public PasswordEncoder getPasswordEncoder() {
        return passwordEncoder;
    }

    public String hashPassword(String plainText) {
        return passwordEncoder.encode(plainText);
    }

    public boolean verifyPassword(String plainText, String cipherText) {
        return passwordEncoder.matches(plainText, cipherText);
    }
}
