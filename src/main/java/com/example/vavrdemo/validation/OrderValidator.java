package com.example.vavrdemo.validation;

import com.example.vavrdemo.domain.Order;
import com.example.vavrdemo.domain.OrderLine;
import com.example.vavrdemo.dto.MembershipRequest;
import com.example.vavrdemo.dto.OrderLineRequest;
import com.example.vavrdemo.dto.QuoteRequest;
import io.vavr.collection.List;
import io.vavr.collection.Seq;
import io.vavr.control.Option;
import io.vavr.control.Try;
import io.vavr.control.Validation;
import java.math.BigDecimal;
import java.util.Currency;
import org.springframework.stereotype.Component;

@Component
public final class OrderValidator {

    private static final int MAX_LINES = 100;
    private static final int MAX_PRODUCT_LENGTH = 100;
    private static final int MAX_QUANTITY = 1000;
    private static final BigDecimal MAX_PRICE = new BigDecimal("1000000");

    public Validation<Seq<String>, Order> validate(final QuoteRequest request) {
        return requireCurrency(request.currency())
                .toEither()
                .map(currency -> validateContent(request, currency))
                .getOrElseGet(error -> Validation.invalid(List.of(error)));
    }

    // Prices depend on the currency, so the currency is checked before everything else.
    private Validation<Seq<String>, Order> validateContent(final QuoteRequest request, final Currency currency) {
        return Validation.combine(
                        requireLines(request.lines(), currency),
                        checkDiscount(request.membership()))
                .ap((lines, discount) -> buildOrder(currency, lines, discount))
                .mapError(this::flatten);
    }

    private Validation<String, Currency> requireCurrency(final String code) {
        return Try.of(() -> Currency.getInstance(code))
                .filter(currency -> currency.getDefaultFractionDigits() >= 0)
                .toValidation(failure -> "currency is not supported");
    }

    private Validation<Seq<String>, Seq<OrderLine>> requireLines(
            final List<OrderLineRequest> lines, final Currency currency) {
        if (lines.size() > MAX_LINES) {
            return Validation.invalid(List.of("at most " + MAX_LINES + " lines are allowed"));
        }
        return Validation.sequence(lines.zipWithIndex()
                        .map(line -> requireLine(line._1, line._2, currency)))
                .mapError(this::distinct);
    }

    private Validation<Seq<String>, OrderLine> requireLine(
            final OrderLineRequest line, final int index, final Currency currency) {
        final var prefix = "lines[" + index + "]";
        return Option.of(line)
                .map(present -> requireFields(present, prefix, currency))
                .getOrElse(() -> Validation.invalid(List.of(prefix + " is required")));
    }

    private Validation<Seq<String>, OrderLine> requireFields(
            final OrderLineRequest line, final String prefix, final Currency currency) {
        return Validation.combine(
                        requireProduct(line.product(), prefix),
                        requirePrice(line.unitPrice(), prefix, currency),
                        requireQuantity(line.quantity(), prefix))
                .ap(this::buildLine);
    }

    private Validation<String, String> requireProduct(final String product, final String prefix) {
        return Option.of(product)
                .map(String::strip)
                .filter(text -> !text.isEmpty() && text.length() <= MAX_PRODUCT_LENGTH)
                .toValidation(prefix + ".product is required, max " + MAX_PRODUCT_LENGTH + " characters");
    }

    private Validation<String, BigDecimal> requirePrice(
            final BigDecimal price, final String prefix, final Currency currency) {
        return Option.of(price)
                .filter(value -> isValidPrice(value, currency))
                .toValidation(prefix + ".unitPrice is not a valid amount");
    }

    private boolean isValidPrice(final BigDecimal price, final Currency currency) {
        return price.signum() > 0
                && price.compareTo(MAX_PRICE) <= 0
                && price.scale() <= currency.getDefaultFractionDigits();
    }

    private Validation<String, Integer> requireQuantity(final Option<Integer> quantity, final String prefix) {
        return quantity.orElse(Option.some(1))
                .filter(value -> value >= 1 && value <= MAX_QUANTITY)
                .toValidation(prefix + ".quantity must be between 1 and " + MAX_QUANTITY);
    }

    private Validation<Seq<String>, Option<Integer>> checkDiscount(final Option<MembershipRequest> membership) {
        return membership.map(this::requireDiscount)
                .getOrElse(() -> Validation.valid(Option.none()));
    }

    private Validation<Seq<String>, Option<Integer>> requireDiscount(final MembershipRequest membership) {
        return Option.of(membership.discountPercent())
                .filter(percent -> percent >= 0 && percent <= 100)
                .map(percent -> Validation.<Seq<String>, Option<Integer>>valid(Option.some(percent)))
                .getOrElse(() -> Validation.invalid(List.of("membership.discountPercent must be between 0 and 100")));
    }

    private Seq<String> flatten(final Seq<Seq<String>> errors) {
        return errors.flatMap(messages -> messages);
    }

    private Seq<String> distinct(final Seq<String> errors) {
        return errors.distinct();
    }

    private Order buildOrder(
            final Currency currency, final Seq<OrderLine> lines, final Option<Integer> discount) {
        return new Order(currency, lines, discount);
    }

    private OrderLine buildLine(final String product, final BigDecimal unitPrice, final Integer quantity) {
        return new OrderLine(product, unitPrice, quantity);
    }
}
