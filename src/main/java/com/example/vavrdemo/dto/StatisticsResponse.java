package com.example.vavrdemo.dto;

import com.example.vavrdemo.domain.CustomerSegment;
import io.vavr.collection.Map;
import io.vavr.collection.Seq;
import io.vavr.collection.Set;
import io.vavr.control.Option;

public record StatisticsResponse(
        Map<String, Integer> customersPerCity,
        Option<String> busiestCity,
        Set<String> emailDomains,
        Map<CustomerSegment, Seq<String>> namesBySegment) {
}
