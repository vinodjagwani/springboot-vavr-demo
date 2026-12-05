package com.example.vavrdemo.domain;

import java.math.BigDecimal;

public record OrderLine(String product, BigDecimal unitPrice, int quantity) {
}
