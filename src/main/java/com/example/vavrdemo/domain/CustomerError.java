package com.example.vavrdemo.domain;

import io.vavr.collection.Seq;

public sealed interface CustomerError {

    record Invalid(Seq<String> messages) implements CustomerError {
    }

    record DuplicateEmail() implements CustomerError {
    }

    record NotFound(long id) implements CustomerError {
    }
}
