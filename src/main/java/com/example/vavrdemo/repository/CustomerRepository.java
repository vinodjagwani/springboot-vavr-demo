package com.example.vavrdemo.repository;

import com.example.vavrdemo.domain.Customer;
import io.vavr.collection.Seq;
import io.vavr.control.Option;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

// Plain Repository, not ListCrudRepository: only Vavr-returning methods are exposed.
public interface CustomerRepository extends Repository<Customer, Long> {

    Customer save(Customer customer);

    Option<Customer> findById(long id);

    Seq<Customer> findAllByOrderById(Pageable pageable);

    // shortcut: statistics cover the first 1000 customers only, aggregate in SQL beyond that.
    Seq<Customer> findTop1000ByOrderById();
}
