package com.example.vavrdemo.patterns;

import static org.assertj.core.api.Assertions.assertThat;

import io.vavr.collection.List;
import io.vavr.concurrent.Future;
import io.vavr.concurrent.Promise;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

final class ConcurrencyTest {

    @Test
    @DisplayName("Future maps, zips and combines asynchronous results")
    void testFutureComposition() {
        final var first = Future.of(() -> 20);
        final var second = Future.of(() -> 22);

        final var sum = first.zip(second).map(pair -> pair._1 + pair._2);
        final var all = Future.sequence(List.of(first, second));

        assertThat(sum.get()).isEqualTo(42);
        assertThat(all.get()).containsExactly(20, 22);
    }

    @Test
    @DisplayName("Future recovers from a failure")
    void testFutureRecovery() {
        final var result = Future.<Integer>of(() -> Integer.parseInt("x"))
                .recover(failure -> -1);

        assertThat(result.get()).isEqualTo(-1);
    }

    @Test
    @DisplayName("Promise completes its Future exactly once")
    void testPromise() {
        final var promise = Promise.<String>make();

        promise.success("done");

        assertThat(promise.trySuccess("again")).isFalse();
        assertThat(promise.future().get()).isEqualTo("done");
    }
}
