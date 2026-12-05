package com.example.vavrdemo.patterns;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.vavr.Tuple;
import io.vavr.collection.Array;
import io.vavr.collection.BitSet;
import io.vavr.collection.CharSeq;
import io.vavr.collection.HashMap;
import io.vavr.collection.HashMultimap;
import io.vavr.collection.HashSet;
import io.vavr.collection.LinkedHashMap;
import io.vavr.collection.List;
import io.vavr.collection.PriorityQueue;
import io.vavr.collection.Queue;
import io.vavr.collection.Stream;
import io.vavr.collection.Tree;
import io.vavr.collection.TreeMap;
import io.vavr.collection.TreeSet;
import io.vavr.collection.Vector;
import java.util.ArrayList;
import java.util.Collections;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

final class CollectionsTest {

    @Test
    @DisplayName("prepend returns a new list that shares the old one as its tail")
    void testListIsPersistent() {
        final var original = List.of("b", "c");

        final var extended = original.prepend("a");

        assertThat(original).containsExactly("b", "c");
        assertThat(extended).containsExactly("a", "b", "c");
        assertThat(extended.tail()).isSameAs(original);
    }

    @Test
    @DisplayName("the java.util view rejects mutation")
    void testJavaViewIsReadOnly() {
        final var view = List.of("a").asJava();

        assertThatThrownBy(() -> view.add("b")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("folds, partitions, groups and zips")
    void testListOperations() {
        final var numbers = someNumbers();

        assertThat(numbers.foldLeft(0, Integer::sum)).isEqualTo(15);
        assertThat(numbers.partition(number -> number % 2 == 0)._1).containsExactly(2, 4);
        assertThat(numbers.grouped(2).toList()).hasSize(3);
        assertThat(numbers.sliding(2).toList()).hasSize(4);
        assertThat(numbers.zipWithIndex().head()).isEqualTo(Tuple.of(1, 0));
        assertThat(numbers.intersperse(0).mkString("")).isEqualTo("102030405");
    }

    @Test
    @DisplayName("takes, drops and finds without a stream")
    void testSlicingAndSearch() {
        final var numbers = someNumbers();

        assertThat(numbers.take(2)).containsExactly(1, 2);
        assertThat(numbers.drop(3)).containsExactly(4, 5);
        assertThat(numbers.find(number -> number > 2).get()).isEqualTo(3);
        assertThat(numbers.find(number -> number > 9).isEmpty()).isTrue();
    }

    @Test
    @DisplayName("a JDK unmodifiable view follows its source, a Vavr list does not change")
    void testUnmodifiableViewIsNotImmutable() {
        final var source = aMutableList();
        final var view = Collections.unmodifiableList(source);
        final var snapshot = List.ofAll(source);

        source.add(3);

        assertThat(view).containsExactly(1, 2, 3);
        assertThat(snapshot).containsExactly(1, 2);
    }

    @Test
    @DisplayName("Vector and Array update by index without changing the original")
    void testIndexedSequences() {
        final var vector = Vector.of(1, 2, 3);
        final var array = Array.of(1, 2, 3);

        assertThat(vector.update(0, 9).append(4)).containsExactly(9, 2, 3, 4);
        assertThat(array.update(2, 9)).containsExactly(1, 2, 9);
        assertThat(vector).containsExactly(1, 2, 3);
        assertThat(array).containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("Queue is first in first out and PriorityQueue is smallest first")
    void testQueues() {
        final var dequeued = Queue.of(1, 2).enqueue(3).dequeue();

        assertThat(dequeued._1).isEqualTo(1);
        assertThat(dequeued._2).containsExactly(2, 3);
        assertThat(PriorityQueue.of(3, 1, 2).head()).isEqualTo(1);
    }

    @Test
    @DisplayName("Stream is lazy and can be infinite")
    void testStream() {
        final var evens = Stream.from(1)
                .filter(number -> number % 2 == 0)
                .take(3);

        assertThat(evens).containsExactly(2, 4, 6);
        assertThat(Stream.iterate(1, number -> number * 3).take(4)).containsExactly(1, 3, 9, 27);
    }

    @Test
    @DisplayName("sets support union, intersection, difference and ordering")
    void testSets() {
        final var left = HashSet.of(1, 2, 3);
        final var right = HashSet.of(3, 4);

        assertThat(left.union(right)).containsExactlyInAnyOrder(1, 2, 3, 4);
        assertThat(left.intersect(right)).containsExactly(3);
        assertThat(left.diff(right)).containsExactlyInAnyOrder(1, 2);
        assertThat(TreeSet.of(3, 1, 2)).containsExactly(1, 2, 3);
        assertThat(BitSet.of(1, 5).contains(5)).isTrue();
    }

    @Test
    @DisplayName("maps return new instances on change and keep their ordering rules")
    void testMaps() {
        final var original = HashMap.of("Pune", 1);

        final var updated = original.put("Delhi", 2);

        assertThat(original.get("Delhi").isEmpty()).isTrue();
        assertThat(updated.get("Delhi").get()).isEqualTo(2);
        assertThat(TreeMap.of("b", 2, "a", 1).keySet()).containsExactly("a", "b");
        assertThat(LinkedHashMap.of("b", 2, "a", 1).keySet()).containsExactly("b", "a");
    }

    @Test
    @DisplayName("Multimap keeps several values per key")
    void testMultimap() {
        final var tags = HashMultimap.withSeq()
                .<String, String>empty()
                .put("ann", "vip")
                .put("ann", "new");

        assertThat(tags.get("ann").get()).containsExactly("vip", "new");
    }

    @Test
    @DisplayName("CharSeq and Tree offer the same functional operations")
    void testCharSeqAndTree() {
        assertThat(CharSeq.of("vavr").reverse().mkString()).isEqualTo("rvav");
        assertThat(aTree().values()).containsExactly(1, 2, 3);
    }

    private List<Integer> someNumbers() {
        return List.of(1, 2, 3, 4, 5);
    }

    private ArrayList<Integer> aMutableList() {
        return new ArrayList<>(java.util.List.of(1, 2));
    }

    private Tree.Node<Integer> aTree() {
        return Tree.of(1, Tree.of(2), Tree.of(3));
    }
}
