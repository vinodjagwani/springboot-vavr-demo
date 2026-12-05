package com.example.vavrdemo.validation;

import com.example.vavrdemo.domain.Customer;
import com.example.vavrdemo.dto.CustomerRequest;
import io.vavr.Function1;
import io.vavr.collection.Seq;
import io.vavr.control.Option;
import io.vavr.control.Validation;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public final class CustomerValidator {

    private static final int MAX_LENGTH = 100;
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+");
    // The lookahead requires at least seven digits among the separators.
    private static final Pattern PHONE = Pattern.compile("(?=(?:\\D*\\d){7})\\+?[0-9 -]{7,19}");
    private static final Function1<String, String> LOWER_CASE =
            Function1.of(email -> email.toLowerCase(Locale.ROOT));

    public Validation<Seq<String>, Customer> validate(final CustomerRequest request) {
        return Validation.combine(
                        requireText("name", request.name()),
                        requireEmail(request.email()),
                        requireText("city", request.city()),
                        checkPhone(request.phone()))
                .ap(this::buildCustomer);
    }

    private Validation<String, String> requireText(final String field, final String value) {
        return Option.of(value)
                .map(String::strip)
                .filter(text -> !text.isEmpty() && text.length() <= MAX_LENGTH)
                .toValidation(field + " is required, max " + MAX_LENGTH + " characters");
    }

    private Validation<String, String> requireEmail(final String value) {
        return requireText("email", value)
                .map(LOWER_CASE)
                .filter(email -> EMAIL.matcher(email).matches())
                .getOrElse(() -> Validation.invalid("email is not valid"));
    }

    private Validation<String, Option<String>> checkPhone(final Option<String> phone) {
        return phone.map(this::requirePhone)
                .getOrElse(() -> Validation.valid(Option.none()));
    }

    private Validation<String, Option<String>> requirePhone(final String phone) {
        return PHONE.matcher(phone).matches()
                ? Validation.valid(Option.some(phone))
                : Validation.invalid("phone is not valid");
    }

    private Customer buildCustomer(
            final String name, final String email, final String city, final Option<String> phone) {
        return new Customer(null, name, email, city, phone.getOrNull());
    }
}
