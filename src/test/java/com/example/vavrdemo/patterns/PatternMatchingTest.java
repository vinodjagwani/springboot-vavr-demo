package com.example.vavrdemo.patterns;

import static io.vavr.API.$;
import static io.vavr.API.Case;
import static io.vavr.API.Match;
import static io.vavr.API.run;
import static io.vavr.Patterns.$Cons;
import static io.vavr.Patterns.$Failure;
import static io.vavr.Patterns.$Invalid;
import static io.vavr.Patterns.$Left;
import static io.vavr.Patterns.$Nil;
import static io.vavr.Patterns.$None;
import static io.vavr.Patterns.$Right;
import static io.vavr.Patterns.$Some;
import static io.vavr.Patterns.$Success;
import static io.vavr.Patterns.$Tuple2;
import static io.vavr.Patterns.$Valid;
import static io.vavr.Predicates.anyOf;
import static io.vavr.Predicates.instanceOf;
import static io.vavr.Predicates.is;
import static io.vavr.Predicates.isIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.vavr.MatchError;
import io.vavr.Tuple;
import io.vavr.collection.List;
import io.vavr.control.Either;
import io.vavr.control.Option;
import io.vavr.control.Try;
import io.vavr.control.Validation;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

final class PatternMatchingTest {

    @Test
    @DisplayName("matches by value, by predicate and by wildcard")
    void testAtomicPatterns() {
        assertThat(describe(1)).isEqualTo("one");
        assertThat(describe(3)).isEqualTo("small");
        assertThat(describe(10)).isEqualTo("ten or twenty");
        assertThat(describe(99)).isEqualTo("other");
    }

    @Test
    @DisplayName("matches on the runtime type")
    void testTypePredicates() {
        final Object value = "text";

        final var result = Match(value).of(
                Case($(anyOf(instanceOf(Integer.class), instanceOf(Long.class))), "number"),
                Case($(instanceOf(String.class)), "string"),
                Case($(), "unknown"));

        assertThat(result).isEqualTo("string");
    }

    @Test
    @DisplayName("decomposes Option and Try")
    void testOptionAndTryPatterns() {
        final var option = Match(Option.of(5)).of(
                Case($Some($()), number -> "got " + number),
                Case($None(), "nothing"));
        final var attempt = Match(Try.of(() -> Integer.parseInt("x"))).of(
                Case($Success($()), number -> "parsed " + number),
                Case($Failure($(instanceOf(NumberFormatException.class))), "not a number"));

        assertThat(option).isEqualTo("got 5");
        assertThat(attempt).isEqualTo("not a number");
    }

    @Test
    @DisplayName("decomposes Either and Validation")
    void testEitherAndValidationPatterns() {
        final var either = Match(aLeft("bad")).of(
                Case($Right($()), number -> "right " + number),
                Case($Left($()), error -> "left " + error));
        final var validation = Match(aValid(7)).of(
                Case($Valid($()), number -> "valid " + number),
                Case($Invalid($()), error -> "invalid " + error));

        assertThat(either).isEqualTo("left bad");
        assertThat(validation).isEqualTo("valid 7");
    }

    @Test
    @DisplayName("decomposes tuples")
    void testTuplePattern() {
        final var route = Match(Tuple.of("GET", "/customers")).of(
                Case($Tuple2($(is("GET")), $()), (method, path) -> "read " + path),
                Case($(), "write"));

        assertThat(route).isEqualTo("read /customers");
    }

    @Test
    @DisplayName("decomposes a list into head and tail")
    void testListPatterns() {
        assertThat(headOf(List.of(1, 2, 3))).isEqualTo("head 1, rest 2");
        assertThat(headOf(List.empty())).isEqualTo("empty");
    }

    // Always call run inside a lambda, otherwise every case body executes eagerly.
    @Test
    @DisplayName("runs a side effect only for the matching case")
    void testSideEffects() {
        final var seen = new AtomicReference<String>();

        Match(4).of(
                Case($(isIn(2, 4, 6)), number -> run(() -> seen.set("even"))),
                Case($(), number -> run(() -> seen.set("odd"))));

        assertThat(seen).hasValue("even");
    }

    @Test
    @DisplayName("returns none or throws when nothing matches")
    void testNonExhaustive() {
        final var result = Match(5).option(Case($(0), "zero"));

        assertThat(result.isEmpty()).isTrue();
        assertThatThrownBy(() -> Match(5).of(Case($(0), "zero"))).isInstanceOf(MatchError.class);
    }

    private String describe(final int number) {
        return Match(number).of(
                Case($(1), "one"),
                Case($(candidate -> candidate < 5), "small"),
                Case($(isIn(10, 20)), "ten or twenty"),
                Case($(), "other"));
    }

    private String headOf(final List<Integer> numbers) {
        return Match(numbers).of(
                Case($Cons($(), $()), (head, tail) -> "head " + head + ", rest " + tail.size()),
                Case($Nil(), "empty"));
    }

    private Either<String, Integer> aLeft(final String error) {
        return Either.left(error);
    }

    private Validation<String, Integer> aValid(final int number) {
        return Validation.valid(number);
    }
}
