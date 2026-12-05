package com.example.vavrdemo.domain;

import io.vavr.collection.Seq;
import io.vavr.control.Option;
import java.util.Currency;

public record Order(Currency currency, Seq<OrderLine> lines, Option<Integer> discountPercent) {
}
