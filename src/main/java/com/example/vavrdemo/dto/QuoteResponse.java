package com.example.vavrdemo.dto;

import io.vavr.control.Option;
import java.math.BigDecimal;

public record QuoteResponse(String currency, BigDecimal total, int itemCount, Option<Integer> discountPercent) {
}
