package com.example.vavrdemo.dto;

public record ComparisonResponse(CustomerResponse first, CustomerResponse second, boolean sameCity) {
}
