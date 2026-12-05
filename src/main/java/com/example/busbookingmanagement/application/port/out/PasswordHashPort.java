package com.example.busbookingmanagement.application.port.out;

public interface PasswordHashPort {
    String encode(String rawPassword);
}
