package com.example.vavrdemo.patterns;

import static org.assertj.core.api.Assertions.assertThat;

import io.vavr.collection.List;
import io.vavr.control.Either;
import io.vavr.control.Option;
import io.vavr.control.Try;
import io.vavr.control.Validation;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

final class ControlTypesTest {

    @Test
    @DisplayName("Option maps, filters and falls back without null checks")
    void testOption() {
        final var name = Option.of("vavr");

        final var shouted = name.map(String::toUpperCase).filter(text -> text.startsWith("V"));

        assertThat(shouted.getOrElse("none")).isEqualTo("VAVR");
        assertThat(Option.<String>of(null).fold(() -> "empty", text -> text)).isEqualTo("empty");
        assertThat(Option.when(false, "hidden").isEmpty()).isTrue();
        assertThat(Option.sequence(List.of(Option.some(1), Option.none())).isEmpty()).isTrue();
        assertThat(name.toJavaOptional()).contains("vavr");
    }

    @Test
    @DisplayName("Try captures an exception, recovers and runs the finalizer")
    void testTry() {
        final var finished = new AtomicBoolean();

        final var parsed = Try.of(() -> Integer.parseInt("x"))
                .recover(NumberFormatException.class, failure -> -1)
                .andFinally(() -> finished.set(true));

        assertThat(parsed.get()).isEqualTo(-1);
        assertThat(finished).isTrue();
        assertThat(Try.success(2).filter(number -> number > 5).isFailure()).isTrue();
        assertThat(Try.failure(anError()).toEither().isLeft()).isTrue();
    }

    @Test
    @DisplayName("Try.withResources closes the resource")
    void testTryWithResources() {
        final var closed = new AtomicBoolean();

        final var result = Try.withResources(() -> aResource(closed))
                .of(resource -> "used");

        assertThat(result.get()).isEqualTo("used");
        assertThat(closed).isTrue();
    }

    @Test
    @DisplayName("Either chains the right side and keeps the first left")
    void testEither() {
        final Either<String, Integer> start = Either.right(10);

        final var result = start.map(number -> number + 1)
                .flatMap(number -> Either.<String, Integer>left("too big: " + number))
                .map(number -> number * 100);

        assertThat(result.getLeft()).isEqualTo("too big: 11");
        assertThat(result.swap().get()).isEqualTo("too big: 11");
        assertThat(start.bimap(String::length, String::valueOf).get()).isEqualTo("10");
    }

    @Test
    @DisplayName("Validation collects every error")
    void testValidation() {
        final var result = Validation.combine(anInvalid("name"), anInvalid("email"))
                .ap((name, email) -> name + email);

        assertThat(result.getError()).containsExactly("name", "email");
    }

    private IllegalStateException anError() {
        return new IllegalStateException("boom");
    }

    private AutoCloseable aResource(final AtomicBoolean closed) {
        return () -> closed.set(true);
    }

    private Validation<String, String> anInvalid(final String error) {
        return Validation.invalid(error);
    }
}
