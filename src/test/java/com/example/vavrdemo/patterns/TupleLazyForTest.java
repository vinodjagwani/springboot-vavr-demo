package com.example.vavrdemo.patterns;

import static io.vavr.API.For;
import static org.assertj.core.api.Assertions.assertThat;

import io.vavr.Lazy;
import io.vavr.Tuple;
import io.vavr.Tuple2;
import io.vavr.collection.List;
import io.vavr.control.Option;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

final class TupleLazyForTest {

    @Test
    @DisplayName("tuples map, swap, append and apply without changing the original")
    void testTuple() {
        final var language = aLanguage();

        final String joined = language.apply((name, version) -> name + version);

        assertThat(language.map1(String::toUpperCase)._1).isEqualTo("JAVA");
        assertThat(language.swap()._1).isEqualTo(25);
        assertThat(language.update2(26)._2).isEqualTo(26);
        assertThat(language.append(true)._3).isTrue();
        assertThat(joined).isEqualTo("Java25");
        assertThat(language).isEqualTo(aLanguage());
    }

    @Test
    @DisplayName("Lazy evaluates once and only when asked")
    void testLazy() {
        final var calls = new AtomicInteger();
        final var lazy = Lazy.of(calls::incrementAndGet);

        assertThat(lazy.isEvaluated()).isFalse();
        lazy.get();
        lazy.get();

        assertThat(calls).hasValue(1);
    }

    @Test
    @DisplayName("For combines lists and options")
    void testForComprehension() {
        final var pairs = For(List.of(1, 2), List.of("a", "b"))
                .yield((number, letter) -> number + letter);
        final var sum = For(Option.some(1), Option.<Integer>none())
                .yield(Integer::sum);

        assertThat(pairs).containsExactly("1a", "1b", "2a", "2b");
        assertThat(sum.isEmpty()).isTrue();
    }

    private Tuple2<String, Integer> aLanguage() {
        return Tuple.of("Java", 25);
    }
}
