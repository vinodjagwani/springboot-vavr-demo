package com.example.vavrdemo.controller;

import com.example.vavrdemo.domain.Customer;
import com.example.vavrdemo.domain.CustomerError;
import com.example.vavrdemo.dto.ComparisonResponse;
import com.example.vavrdemo.dto.CustomerRequest;
import com.example.vavrdemo.dto.CustomerResponse;
import com.example.vavrdemo.dto.ErrorResponse;
import com.example.vavrdemo.service.CustomerService;
import io.vavr.Tuple2;
import io.vavr.collection.List;
import io.vavr.collection.Seq;
import io.vavr.control.Option;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public final class CustomerController {

    private final CustomerService service;

    public CustomerController(final CustomerService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<?> register(@RequestBody final CustomerRequest request) {
        return service.register(request)
                .fold(this::toErrorResponse, this::toCreatedResponse);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> find(@PathVariable final long id) {
        return service.find(id)
                .fold(this::toErrorResponse, this::toOkResponse);
    }

    @GetMapping
    ResponseEntity<?> findPage(
            @RequestParam(defaultValue = "0") final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return service.findPage(page, size)
                .fold(this::toErrorResponse, this::toPageResponse);
    }

    @GetMapping("/compare")
    ResponseEntity<?> compare(@RequestParam final long first, @RequestParam final long second) {
        return service.findPair(first, second)
                .fold(this::toErrorResponse, this::toComparisonResponse);
    }

    private ResponseEntity<ErrorResponse> toErrorResponse(final CustomerError error) {
        return switch (error) {
            case CustomerError.Invalid(final var messages) ->
                    buildError(HttpStatus.BAD_REQUEST, messages);
            case CustomerError.DuplicateEmail() ->
                    buildError(HttpStatus.CONFLICT, List.of("email already registered"));
            case CustomerError.NotFound(final var id) ->
                    buildError(HttpStatus.NOT_FOUND, List.of("customer " + id + " not found"));
        };
    }

    private ResponseEntity<ErrorResponse> buildError(final HttpStatus status, final Seq<String> messages) {
        return ResponseEntity.status(status).body(new ErrorResponse(messages));
    }

    private ResponseEntity<CustomerResponse> toCreatedResponse(final Customer customer) {
        return ResponseEntity.created(URI.create("/api/customers/" + customer.id()))
                .body(toResponse(customer));
    }

    private ResponseEntity<CustomerResponse> toOkResponse(final Customer customer) {
        return ResponseEntity.ok(toResponse(customer));
    }

    private ResponseEntity<Seq<CustomerResponse>> toPageResponse(final Seq<Customer> customers) {
        return ResponseEntity.ok(customers.map(this::toResponse));
    }

    private ResponseEntity<ComparisonResponse> toComparisonResponse(final Tuple2<Customer, Customer> pair) {
        return ResponseEntity.ok(pair.apply(this::buildComparison));
    }

    private ComparisonResponse buildComparison(final Customer first, final Customer second) {
        return new ComparisonResponse(
                toResponse(first), toResponse(second), first.city().equals(second.city()));
    }

    private CustomerResponse toResponse(final Customer customer) {
        return new CustomerResponse(
                customer.id(), customer.name(), customer.email(), customer.city(), Option.of(customer.phone()));
    }
}
