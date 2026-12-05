package com.example.vavrdemo.service;

import static io.vavr.API.For;

import com.example.vavrdemo.domain.Customer;
import com.example.vavrdemo.domain.CustomerError;
import com.example.vavrdemo.dto.CustomerRequest;
import com.example.vavrdemo.repository.CustomerRepository;
import com.example.vavrdemo.validation.CustomerValidator;
import com.example.vavrdemo.validation.PageValidator;
import io.vavr.Tuple;
import io.vavr.Tuple2;
import io.vavr.collection.Seq;
import io.vavr.control.Either;
import io.vavr.control.Try;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public final class CustomerService {

    private static final Logger log = LoggerFactory.getLogger(CustomerService.class);

    private final CustomerRepository repository;
    private final CustomerValidator customerValidator;
    private final PageValidator pageValidator;

    public CustomerService(
            final CustomerRepository repository,
            final CustomerValidator customerValidator,
            final PageValidator pageValidator) {
        this.repository = repository;
        this.customerValidator = customerValidator;
        this.pageValidator = pageValidator;
    }

    public Either<CustomerError, Customer> register(final CustomerRequest request) {
        return customerValidator.validate(request)
                .toEither()
                .mapLeft(this::invalid)
                .flatMap(this::save);
    }

    public Either<CustomerError, Customer> find(final long id) {
        return repository.findById(id)
                .toEither(() -> notFound(id));
    }

    // For-comprehension: yields the first left, although both lookups have already run.
    public Either<CustomerError, Tuple2<Customer, Customer>> findPair(final long firstId, final long secondId) {
        return For(find(firstId), find(secondId))
                .yield(Tuple::of);
    }

    public Either<CustomerError, Seq<Customer>> findPage(final int page, final int size) {
        return pageValidator.validate(page, size)
                .toEither()
                .mapLeft(this::invalid)
                .map(repository::findAllByOrderById);
    }

    private CustomerError invalid(final Seq<String> messages) {
        return new CustomerError.Invalid(messages);
    }

    // The unique constraint decides duplicates, so concurrent requests cannot both succeed.
    private Either<CustomerError, Customer> save(final Customer customer) {
        return Try.of(() -> repository.save(customer))
                .map(Either::<CustomerError, Customer>right)
                .recover(DuplicateKeyException.class, failure -> duplicateEmail())
                .get();
    }

    private Either<CustomerError, Customer> duplicateEmail() {
        log.debug("Registration rejected: email already registered");
        return Either.left(new CustomerError.DuplicateEmail());
    }

    private CustomerError notFound(final long id) {
        return new CustomerError.NotFound(id);
    }
}
