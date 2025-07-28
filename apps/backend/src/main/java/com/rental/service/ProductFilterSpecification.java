//package com.rental.service;
//
//import com.rental.entity.Product;
//import jakarta.persistence.criteria.*;
//import org.springframework.data.jpa.domain.Specification;
//
//import java.util.Map;
//
//public class ProductFilterSpecification {
//
//    public static Specification<Product> getFilteredProducts(Map<String, String> filters) {
//        return (Root<Product> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
//            Predicate predicate = cb.conjunction();
//
//            for (Map.Entry<String, String> entry : filters.entrySet()) {
//                String key = entry.getKey();
//                String value = entry.getValue();
//
//                if (value != null && !value.isBlank()) {
//                    if (key.startsWith("specification.")) {
//                        String specField = key.substring("specification.".length());
//                        predicate = cb.and(predicate,
//                                cb.like(cb.lower(root.get("specification").get(specField).as(String.class)), "%" + value.toLowerCase() + "%"));
//                    } else {
//                        predicate = cb.and(predicate,
//                                cb.like(cb.lower(root.get(key).as(String.class)), "%" + value.toLowerCase() + "%"));
//                    }
//                }
//            }
//
//            return predicate;
//        };
//    }
//}

package com.rental.service;

import com.rental.entity.Product;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.Map;

public class ProductFilterSpecification {

	public static Specification<Product> getFilteredProducts(Map<String, String> filters) {
	    return (root, query, cb) -> {
	        Predicate predicate = cb.conjunction();
	        for (Map.Entry<String, String> entry : filters.entrySet()) {
	            String key   = entry.getKey();
	            String value = entry.getValue();
	            if (value == null || value.isBlank()) continue;

	            try {
	                if (key.startsWith("specification.")) {
	                    String specField = key.substring("specification.".length());
	                    predicate = cb.and(predicate,
	                        cb.like(
	                            cb.lower(root.get("specification").get(specField).as(String.class)),
	                            "%" + value.toLowerCase() + "%"
	                        )
	                    );
	                } else {
	                    predicate = cb.and(predicate,
	                        cb.like(
	                            cb.lower(root.get(key).as(String.class)),
	                            "%" + value.toLowerCase() + "%"
	                        )
	                    );
	                }
	            } catch (IllegalArgumentException ignored) {
	            }
	        }
	        return predicate;
	    };
	}

}

