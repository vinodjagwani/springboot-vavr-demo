package com.example.vavrdemo.dto;

import io.vavr.collection.List;
import io.vavr.control.Option;

public record QuoteRequest(String currency, List<OrderLineRequest> lines, Option<MembershipRequest> membership) {
}
