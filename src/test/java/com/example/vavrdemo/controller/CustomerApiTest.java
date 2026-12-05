package com.example.vavrdemo.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
final class CustomerApiTest {

    private final MockMvcTester mvc;
    private final JdbcClient jdbc;

    @Autowired
    CustomerApiTest(final MockMvcTester mvc, final JdbcClient jdbc) {
        this.mvc = mvc;
        this.jdbc = jdbc;
    }

    @BeforeEach
    void clearCustomers() {
        jdbc.sql("DELETE FROM customer").update();
    }

    @Test
    @DisplayName("registers a customer without phone and returns a null phone")
    void testRegisterWithoutPhone() {
        final var result = register(aCustomerJson("Ann", "Ann@Example.com", "Pune"));

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .hasPathSatisfying("$.email", email -> email.assertThat().isEqualTo("ann@example.com"))
                .hasPathSatisfying("$.phone", phone -> phone.assertThat().isNull());
    }

    @Test
    @DisplayName("accepts an explicit null phone")
    void testRegisterWithNullPhone() {
        final var result = register(aCustomerJsonWithPhone("null"));

        assertThat(result).hasStatus(HttpStatus.CREATED);
    }

    @Test
    @DisplayName("reports every validation error at once")
    void testRegisterAccumulatesErrors() {
        final var result = register(aCustomerJson(" ", "nope", ""));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.errors")
                .asArray()
                .hasSize(3);
    }

    @Test
    @DisplayName("rejects an invalid phone")
    void testRegisterRejectsInvalidPhone() {
        final var result = register(aCustomerJsonWithPhone("\"abc\""));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("rejects a phone made only of separators")
    void testRegisterRejectsPhoneWithoutDigits() {
        final var result = register(aCustomerJsonWithPhone("\"-------\""));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("returns conflict for an already registered email")
    void testRegisterDuplicateEmail() {
        register(aCustomerJson("Ann", "ann@example.com", "Pune"));

        final var result = register(aCustomerJson("Bob", "ANN@example.com", "Delhi"));

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("finds a registered customer including its phone")
    void testFindExisting() {
        final var created = register(aCustomerJsonWithPhone("\"+91 98765 43210\""));

        final var result = get(locationOf(created));

        assertThat(result).hasStatusOk()
                .bodyJson()
                .extractingPath("$.phone")
                .isEqualTo("+91 98765 43210");
    }

    @Test
    @DisplayName("returns not found for an unknown id")
    void testFindUnknown() {
        assertThat(get("/api/customers/999999")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("returns customers page by page in id order")
    void testFindPage() {
        register(aCustomerJson("Ann", "ann@example.com", "Pune"));
        register(aCustomerJson("Bob", "bob@example.com", "Pune"));

        final var result = get("/api/customers?page=1&size=1");

        assertThat(result).hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Bob");
    }

    @Test
    @DisplayName("rejects invalid paging with all errors")
    void testFindPageRejectsInvalidPaging() {
        final var result = get("/api/customers?page=-1&size=101");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.errors")
                .asArray()
                .hasSize(2);
    }

    @Test
    @DisplayName("compares the cities of two customers")
    void testCompare() {
        final var ann = idOf(register(aCustomerJson("Ann", "ann@example.com", "Pune")));
        final var bob = idOf(register(aCustomerJson("Bob", "bob@example.com", "Pune")));

        final var result = get("/api/customers/compare?first=" + ann + "&second=" + bob);

        assertThat(result).hasStatusOk()
                .bodyJson()
                .extractingPath("$.sameCity")
                .isEqualTo(true);
    }

    @Test
    @DisplayName("compare returns not found when one customer is missing")
    void testCompareWithUnknown() {
        final var ann = idOf(register(aCustomerJson("Ann", "ann@example.com", "Pune")));

        final var result = get("/api/customers/compare?first=" + ann + "&second=999999");

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("summarises cities, domains and segments")
    void testStatistics() {
        register(aCustomerJson("Ann", "ann@gmail.com", "Pune"));
        register(aCustomerJson("Bob", "bob@acme.com", "Pune"));
        register(aCustomerJson("Cid", "cid@acme.com", "Delhi"));

        final var result = get("/api/customers/statistics");

        assertThat(result).hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.busiestCity", city -> city.assertThat().isEqualTo("Pune"))
                .hasPathSatisfying("$.customersPerCity.Delhi", count -> count.assertThat().isEqualTo(1))
                .hasPathSatisfying("$.emailDomains",
                        domains -> domains.assertThat().asArray().containsExactly("acme.com", "gmail.com"))
                .hasPathSatisfying("$.namesBySegment.PERSONAL",
                        names -> names.assertThat().asArray().containsExactly("Ann"));
    }

    @Test
    @DisplayName("has no busiest city when there are no customers")
    void testStatisticsWhenEmpty() {
        assertThat(get("/api/customers/statistics")).hasStatusOk()
                .bodyJson()
                .extractingPath("$.busiestCity")
                .isNull();
    }

    @Test
    @DisplayName("groups customer names by city")
    void testNamesByCity() {
        register(aCustomerJson("Ann", "ann@example.com", "Pune"));
        register(aCustomerJson("Bob", "bob@example.com", "Pune"));

        assertThat(get("/api/customers/by-city")).hasStatusOk()
                .bodyJson()
                .extractingPath("$.Pune")
                .asArray()
                .containsExactly("Ann", "Bob");
    }

    private MvcTestResult register(final String json) {
        return mvc.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    private MvcTestResult get(final String uri) {
        return mvc.get().uri(uri).exchange();
    }

    private String locationOf(final MvcTestResult created) {
        return created.getResponse().getHeader("Location");
    }

    private String idOf(final MvcTestResult created) {
        final var location = locationOf(created);
        return location.substring(location.lastIndexOf('/') + 1);
    }

    private String aCustomerJson(final String name, final String email, final String city) {
        return """
                {"name": "%s", "email": "%s", "city": "%s"}
                """.formatted(name, email, city);
    }

    private String aCustomerJsonWithPhone(final String rawPhone) {
        return """
                {"name": "Ann", "email": "ann@example.com", "city": "Pune", "phone": %s}
                """.formatted(rawPhone);
    }
}
