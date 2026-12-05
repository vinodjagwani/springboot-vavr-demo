package com.example.vavrdemo.patterns;

import static org.assertj.core.api.Assertions.assertThat;

import io.vavr.CheckedFunction1;
import io.vavr.Function1;
import io.vavr.Function2;
import io.vavr.Function3;
import io.vavr.PartialFunction;
import io.vavr.Tuple;
import io.vavr.collection.List;
import io.vavr.control.Option;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

final class FunctionsTest {

    @Test
    @DisplayName("composes functions in either direction")
    void testComposition() {
        final Function1<Integer, Integer> plusOne = number -> number + 1;
        final Function1<Integer, Integer> twice = number -> number * 2;

        assertThat(plusOne.andThen(twice).apply(2)).isEqualTo(6);
        assertThat(plusOne.compose(twice).apply(2)).isEqualTo(5);
    }

    @Test
    @DisplayName("fixes arguments by partial application and currying")
    void testPartialApplicationAndCurrying() {
        final var sum = aSumOfThree();

        assertThat(sum.apply(1, 2).apply(3)).isEqualTo(6);
        assertThat(sum.curried().apply(1).apply(2).apply(3)).isEqualTo(6);
    }

    @Test
    @DisplayName("accepts a tuple or reversed arguments")
    void testTupledAndReversed() {
        final Function2<Integer, Integer, Integer> minus = (left, right) -> left - right;

        assertThat(minus.tupled().apply(Tuple.of(5, 3))).isEqualTo(2);
        assertThat(minus.reversed().apply(5, 3)).isEqualTo(-2);
    }

    // The memo cache is unbounded: never memoize on untrusted input.
    @Test
    @DisplayName("computes a memoized function once per argument")
    void testMemoization() {
        final var calls = new AtomicInteger();
        final var square = aCountingSquare(calls).memoized();

        square.apply(4);
        square.apply(4);

        assertThat(calls).hasValue(1);
    }

    @Test
    @DisplayName("lifts a throwing function into Option or Try")
    void testLifting() {
        final Function1<String, Option<Integer>> safeParse = Function1.lift(Integer::parseInt);

        assertThat(safeParse.apply("7").get()).isEqualTo(7);
        assertThat(safeParse.apply("x").isEmpty()).isTrue();
        assertThat(Function1.<String, Integer>liftTry(Integer::parseInt).apply("x").isFailure()).isTrue();
    }

    @Test
    @DisplayName("turns a checked function into a standard one")
    void testCheckedFunction() {
        final CheckedFunction1<String, String> shout = text -> text.toUpperCase();

        final var result = List.of("a").map(shout.unchecked());

        assertThat(result).containsExactly("A");
    }

    @Test
    @DisplayName("collect applies a partial function only where it is defined")
    void testPartialFunction() {
        final PartialFunction<Integer, String> evenOnly = PartialFunction.unlift(this::labelIfEven);

        final var result = List.of(1, 2, 3, 4).collect(evenOnly);

        assertThat(result).containsExactly("even 2", "even 4");
    }

    private Function3<Integer, Integer, Integer, Integer> aSumOfThree() {
        return (first, second, third) -> first + second + third;
    }

    private Function1<Integer, Integer> aCountingSquare(final AtomicInteger calls) {
        return number -> {
            calls.incrementAndGet();
            return number * number;
        };
    }

    private Option<String> labelIfEven(final int number) {
        return Option.when(number % 2 == 0, "even " + number);
    }
}
