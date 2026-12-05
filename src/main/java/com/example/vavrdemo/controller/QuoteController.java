package com.example.vavrdemo.controller;

import com.example.vavrdemo.dto.ErrorResponse;
import com.example.vavrdemo.dto.QuoteRequest;
import com.example.vavrdemo.dto.QuoteResponse;
import com.example.vavrdemo.service.QuoteService;
import io.vavr.collection.Seq;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quotes")
public final class QuoteController {

    private final QuoteService service;

    public QuoteController(final QuoteService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<?> quote(@RequestBody final QuoteRequest request) {
        return service.quote(request)
                .fold(this::toBadRequest, this::toOk);
    }

    private ResponseEntity<ErrorResponse> toBadRequest(final Seq<String> errors) {
        return ResponseEntity.badRequest().body(new ErrorResponse(errors));
    }

    private ResponseEntity<QuoteResponse> toOk(final QuoteResponse quote) {
        return ResponseEntity.ok(quote);
    }
}
