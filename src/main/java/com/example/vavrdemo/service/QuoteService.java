package com.example.vavrdemo.service;

import com.example.vavrdemo.domain.Order;
import com.example.vavrdemo.domain.OrderLine;
import com.example.vavrdemo.dto.QuoteRequest;
import com.example.vavrdemo.dto.QuoteResponse;
import com.example.vavrdemo.validation.OrderValidator;
import io.vavr.collection.Seq;
import io.vavr.control.Either;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public final class QuoteService {

    private static final Logger log = LoggerFactory.getLogger(QuoteService.class);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final OrderValidator validator;

    public QuoteService(final OrderValidator validator) {
        this.validator = validator;
    }

    public Either<Seq<String>, QuoteResponse> quote(final QuoteRequest request) {
        return validator.validate(request)
                .toEither()
                .map(this::price);
    }

    private QuoteResponse price(final Order order) {
        log.debug("Pricing order with {} lines", order.lines().size());
        return buildResponse(order, total(order));
    }

    private BigDecimal total(final Order order) {
        final var subtotal = subtotal(order.lines());
        return order.discountPercent()
                .map(percent -> discounted(subtotal, percent))
                .getOrElse(subtotal)
                .setScale(order.currency().getDefaultFractionDigits(), RoundingMode.HALF_UP);
    }

    private BigDecimal subtotal(final Seq<OrderLine> lines) {
        return lines.map(this::lineTotal)
                .foldLeft(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal lineTotal(final OrderLine line) {
        return line.unitPrice().multiply(BigDecimal.valueOf(line.quantity()));
    }

    // Dividing by 100 always terminates, so no rounding happens before the final setScale.
    private BigDecimal discounted(final BigDecimal amount, final int percent) {
        return amount.multiply(BigDecimal.valueOf(100L - percent))
                .divide(HUNDRED);
    }

    private QuoteResponse buildResponse(final Order order, final BigDecimal total) {
        return new QuoteResponse(
                order.currency().getCurrencyCode(),
                total,
                order.lines().foldLeft(0, (count, line) -> count + line.quantity()),
                order.discountPercent());
    }
}
