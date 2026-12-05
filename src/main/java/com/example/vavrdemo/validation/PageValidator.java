package com.example.vavrdemo.validation;

import io.vavr.collection.Seq;
import io.vavr.control.Validation;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public final class PageValidator {

    private static final int MAX_SIZE = 100;

    public Validation<Seq<String>, Pageable> validate(final int page, final int size) {
        return Validation.combine(requirePage(page), requireSize(size))
                .ap(this::buildPageable);
    }

    private Validation<String, Integer> requirePage(final int page) {
        return page >= 0
                ? Validation.valid(page)
                : Validation.invalid("page must not be negative");
    }

    private Validation<String, Integer> requireSize(final int size) {
        return size >= 1 && size <= MAX_SIZE
                ? Validation.valid(size)
                : Validation.invalid("size must be between 1 and " + MAX_SIZE);
    }

    private Pageable buildPageable(final int page, final int size) {
        return PageRequest.of(page, size);
    }
}
