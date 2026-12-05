package com.example.vavrdemo.controller;

import com.example.vavrdemo.dto.StatisticsResponse;
import com.example.vavrdemo.service.CustomerStatisticsService;
import io.vavr.collection.Map;
import io.vavr.collection.Seq;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public final class CustomerStatisticsController {

    private final CustomerStatisticsService service;

    public CustomerStatisticsController(final CustomerStatisticsService service) {
        this.service = service;
    }

    @GetMapping("/statistics")
    StatisticsResponse statistics() {
        return service.statistics();
    }

    @GetMapping("/by-city")
    Map<String, Seq<String>> namesByCity() {
        return service.namesByCity();
    }
}
