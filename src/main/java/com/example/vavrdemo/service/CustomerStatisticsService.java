package com.example.vavrdemo.service;

import static io.vavr.API.$;
import static io.vavr.API.Case;
import static io.vavr.API.Match;
import static io.vavr.Predicates.isIn;

import com.example.vavrdemo.domain.Customer;
import com.example.vavrdemo.domain.CustomerSegment;
import com.example.vavrdemo.dto.StatisticsResponse;
import com.example.vavrdemo.repository.CustomerRepository;
import io.vavr.collection.Map;
import io.vavr.collection.Seq;
import io.vavr.collection.TreeMap;
import io.vavr.control.Option;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public final class CustomerStatisticsService {

    private static final Logger log = LoggerFactory.getLogger(CustomerStatisticsService.class);

    private final CustomerRepository repository;

    public CustomerStatisticsService(final CustomerRepository repository) {
        this.repository = repository;
    }

    public StatisticsResponse statistics() {
        return buildStatistics(snapshot());
    }

    public Map<String, Seq<String>> namesByCity() {
        return groupNamesByCity(snapshot());
    }

    private Seq<Customer> snapshot() {
        final var customers = repository.findTop1000ByOrderById();
        log.debug("Computing statistics over {} customers", customers.size());
        return customers;
    }

    private StatisticsResponse buildStatistics(final Seq<Customer> customers) {
        final var perCity = countPerCity(customers);
        return new StatisticsResponse(
                perCity,
                busiestCity(perCity),
                customers.map(this::domainOf).toSortedSet(),
                namesBySegment(customers));
    }

    private Map<String, Integer> countPerCity(final Seq<Customer> customers) {
        return TreeMap.ofEntries(customers.groupBy(Customer::city)
                .mapValues(Seq::size));
    }

    // Ties go to the first city in alphabetical order.
    private Option<String> busiestCity(final Map<String, Integer> perCity) {
        return perCity.maxBy(entry -> entry._2)
                .map(entry -> entry._1);
    }

    private Map<CustomerSegment, Seq<String>> namesBySegment(final Seq<Customer> customers) {
        return customers.groupBy(this::segmentOf)
                .mapValues(group -> group.map(Customer::name));
    }

    private Map<String, Seq<String>> groupNamesByCity(final Seq<Customer> customers) {
        return customers.groupBy(Customer::city)
                .mapValues(group -> group.map(Customer::name));
    }

    private CustomerSegment segmentOf(final Customer customer) {
        return Match(domainOf(customer)).of(
                Case($(isIn("gmail.com", "outlook.com", "yahoo.com")), CustomerSegment.PERSONAL),
                Case($(), CustomerSegment.BUSINESS));
    }

    private String domainOf(final Customer customer) {
        return customer.email().substring(customer.email().indexOf('@') + 1);
    }
}
