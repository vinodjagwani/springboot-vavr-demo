package com.example.vavrdemo.patterns;

import io.vavr.collection.List;
import io.vavr.test.Arbitrary;
import io.vavr.test.Property;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

final class PropertyBasedTest {

    private static final long SEED = 42L;
    private static final int SIZE = 50;
    private static final int TRIES = 200;

    @Test
    @DisplayName("reversing any list twice gives the same list")
    void testReverseTwice() {
        Property.def("reverse twice is identity")
                .forAll(someLists())
                .suchThat(numbers -> numbers.reverse().reverse().equals(numbers))
                .check(aSeededRandom(), SIZE, TRIES)
                .assertIsSatisfied();
    }

    @Test
    @DisplayName("prepending to any list never changes the original")
    void testPrependKeepsOriginal() {
        Property.def("prepend leaves the original as the tail")
                .forAll(someLists())
                .suchThat(numbers -> numbers.prepend(0).tail() == numbers)
                .check(aSeededRandom(), SIZE, TRIES)
                .assertIsSatisfied();
    }

    private Arbitrary<List<Integer>> someLists() {
        return Arbitrary.list(Arbitrary.integer());
    }

    private Random aSeededRandom() {
        return new Random(SEED);
    }
}
