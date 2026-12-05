package com.example.vavrdemo.dto;

import io.vavr.collection.Seq;

public record ErrorResponse(Seq<String> errors) {
}
