package com.example.vavrdemo.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
final class QuoteApiTest {

    private final MockMvcTester mvc;

    @Autowired
    QuoteApiTest(final MockMvcTester mvc) {
        this.mvc = mvc;
    }

    @Test
    @DisplayName("prices lines, defaults quantity to one and applies the member discount")
    void testQuoteWithDiscount() {
        final var result = quote(aDiscountedOrder());

        assertThat(result).hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.total", total -> total.assertThat().asNumber().isEqualTo(22.5))
                .hasPathSatisfying("$.itemCount", count -> count.assertThat().isEqualTo(3))
                .hasPathSatisfying("$.discountPercent", percent -> percent.assertThat().isEqualTo(10));
    }

    @Test
    @DisplayName("treats a missing list of lines as empty")
    void testQuoteWithMissingLines() {
        assertEmptyQuote(quote(anOrderWithoutLines()));
    }

    @Test
    @DisplayName("treats a null list of lines as empty")
    void testQuoteWithNullLines() {
        assertEmptyQuote(quote(anOrderWithNullLines()));
    }

    @Test
    @DisplayName("reports every error across all lines and the membership")
    void testQuoteAccumulatesErrors() {
        final var result = quote(anInvalidOrder());

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.errors")
                .asArray()
                .containsExactly(
                        "lines[0].product is required, max 100 characters",
                        "lines[0].unitPrice is not a valid amount",
                        "lines[0].quantity must be between 1 and 1000",
                        "lines[1] is required",
                        "membership.discountPercent must be between 0 and 100");
    }

    @Test
    @DisplayName("rejects an unknown currency")
    void testQuoteRejectsUnknownCurrency() {
        assertThat(quote(anOrderInCurrency("ZZZ"))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("rejects more decimals than the currency allows")
    void testQuoteRejectsExcessDecimals() {
        assertThat(quote(anOrderInCurrency("JPY"))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private void assertEmptyQuote(final MvcTestResult result) {
        assertThat(result).hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.itemCount", count -> count.assertThat().isEqualTo(0))
                .hasPathSatisfying("$.discountPercent", percent -> percent.assertThat().isNull());
    }

    private MvcTestResult quote(final String json) {
        return mvc.post()
                .uri("/api/quotes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    private String aDiscountedOrder() {
        return """
                {"currency": "USD",
                 "lines": [{"product": "pen", "unitPrice": 10.00, "quantity": 2},
                           {"product": "pad", "unitPrice": 5.00}],
                 "membership": {"discountPercent": 10}}
                """;
    }

    private String anOrderWithoutLines() {
        return """
                {"currency": "USD"}
                """;
    }

    private String anOrderWithNullLines() {
        return """
                {"currency": "USD", "lines": null}
                """;
    }

    private String anInvalidOrder() {
        return """
                {"currency": "USD",
                 "lines": [{"product": " ", "unitPrice": -1, "quantity": 0}, null],
                 "membership": {"discountPercent": 101}}
                """;
    }

    private String anOrderInCurrency(final String currency) {
        return """
                {"currency": "%s", "lines": [{"product": "pen", "unitPrice": 1.50}]}
                """.formatted(currency);
    }
}
