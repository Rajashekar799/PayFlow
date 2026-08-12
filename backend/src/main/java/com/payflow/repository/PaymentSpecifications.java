package com.payflow.repository;

import com.payflow.entity.Payment;
import com.payflow.entity.PaymentStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA Specifications for the transaction list queries. Using the Criteria API
 * keeps null filter handling type-safe (avoids the "cannot determine data type
 * of parameter" issues seen with nullable JPQL parameters).
 */
public final class PaymentSpecifications {

    private PaymentSpecifications() {
    }

    public static Specification<Payment> forMerchant(Long merchantId, PaymentStatus status, Instant from, Instant to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("merchantId"), merchantId));
            addFilters(predicates, root, cb, status, from, to);
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Payment> forAdmin(PaymentStatus status, Instant from, Instant to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            addFilters(predicates, root, cb, status, from, to);
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static void addFilters(List<Predicate> predicates,
                                   jakarta.persistence.criteria.Root<Payment> root,
                                   jakarta.persistence.criteria.CriteriaBuilder cb,
                                   PaymentStatus status,
                                   Instant from,
                                   Instant to) {
        if (status != null) {
            predicates.add(cb.equal(root.get("status"), status));
        }
        if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
        }
        if (to != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
        }
    }
}
