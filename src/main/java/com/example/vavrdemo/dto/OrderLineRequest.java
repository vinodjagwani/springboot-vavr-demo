package com.example.vavrdemo.dto;

import io.vavr.control.Option;
import java.math.BigDecimal;

public record OrderLineRequest(String product, BigDecimal unitPrice, Option<Integer> quantity) {
}
