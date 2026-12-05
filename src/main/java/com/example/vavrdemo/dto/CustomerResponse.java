package com.example.vavrdemo.dto;

import io.vavr.control.Option;

public record CustomerResponse(long id, String name, String email, String city, Option<String> phone) {
}
