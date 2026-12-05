# springboot-vavr-demo

Customer registration and order quote API built with Spring Boot and Vavr: immutable collections, `Option`, `Either`, `Try`, `Validation`, tuples, `For` and `Match`.

See [ARTICLE.md](ARTICLE.md) for why and how. Examples of further Vavr features are in `src/test/java/com/example/vavrdemo/patterns`.

## Layout

| Package under `com.example.vavrdemo` | Contents |
|---|---|
| `config` | Jackson module registration |
| `controller` | HTTP endpoints |
| `dto` | request and response records |
| `domain` | customer, order, errors, segments |
| `repository` | Spring Data JDBC repository |
| `service` | use cases |
| `validation` | input validation |

## Requirements

Java 25 and Maven 3.9+. Data is kept in an in-memory H2 database and is lost when the application stops.

## Run

From this folder; the API listens on `http://localhost:8080`:

```
mvn spring-boot:run
```

## Test

```
mvn test
```

## API

| Method | Path | Result |
|---|---|---|
| POST | `/api/customers` | 201, 400 with all validation errors, or 409 for a duplicate email |
| GET | `/api/customers/{id}` | 200 or 404 |
| GET | `/api/customers?page=0&size=20` | one page, size 1 to 100, or 400 |
| GET | `/api/customers/compare?first=1&second=2` | both customers and whether they share a city, or 404 |
| GET | `/api/customers/statistics` | counts per city, busiest city, email domains, segments |
| GET | `/api/customers/by-city` | names grouped by city |
| POST | `/api/quotes` | 200 with the order total, or 400 with all validation errors |

Statistics and city grouping cover the first 1000 customers.

Validation errors are returned as `{"errors": [...]}`. Requests that cannot be read, such as malformed JSON or a non-numeric id, get Spring Boot's default error body.

### Customer body

`name`, `email` and `city` are required, up to 100 characters each. `email` must look like `name@domain` and is stored in lower case. `phone` is optional: an optional leading `+`, then 7 to 19 digits, spaces or hyphens, at least 7 of them digits.

```json
{"name": "Ann", "email": "ann@example.com", "city": "Pune", "phone": "+91 98765 43210"}
```

### Quote body

`currency` is a currency code such as `USD`. Each line needs a `product` and a positive `unitPrice` of at most 1000000; `quantity` is 1 to 1000 and defaults to 1. `membership.discountPercent` is 0 to 100, and `membership` is optional. There can be up to 100 lines, and a missing `lines` is an empty order.

```json
{"currency": "USD",
 "lines": [{"product": "pen", "unitPrice": 10.00, "quantity": 2}],
 "membership": {"discountPercent": 10}}
```
