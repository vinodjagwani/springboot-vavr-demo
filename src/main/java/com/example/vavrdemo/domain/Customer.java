package com.example.vavrdemo.domain;

import org.springframework.data.annotation.Id;

public record Customer(@Id Long id, String name, String email, String city, String phone) {
}
