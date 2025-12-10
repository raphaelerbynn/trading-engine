package org.example.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PasswordService {
    private final static BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public BCryptPasswordEncoder getPasswordEncoder() {
        return passwordEncoder;
    }

    public static String hashPassword(String plainText) {
        return passwordEncoder.encode(plainText);
    }

    public boolean verifyPassword(String plainText, String cipherText) {
        return passwordEncoder.matches(plainText, cipherText);
    }
}
