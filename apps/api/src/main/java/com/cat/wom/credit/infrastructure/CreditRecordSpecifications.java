package com.cat.wom.credit.infrastructure;

import com.cat.wom.credit.domain.CreditSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

final class CreditRecordSpecifications {

    private CreditRecordSpecifications() {
    }

    static Specification<CreditRecordEntity> matching(CreditSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (hasText(criteria.primaryIdentity())) {
                predicates.add(cb.like(cb.lower(root.get("primaryIdentity")),
                        contains(criteria.primaryIdentity()), '\\'));
            }
            if (hasText(criteria.customerName())) {
                predicates.add(cb.like(cb.lower(root.get("customerName")),
                        contains(criteria.customerName()), '\\'));
            }
            if (hasText(criteria.creditLimitType())) {
                predicates.add(cb.equal(root.get("creditLimitType"), criteria.creditLimitType()));
            }
            if (criteria.status() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.status().name()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String contains(String raw) {
        String escaped = raw.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
