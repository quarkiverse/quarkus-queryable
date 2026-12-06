package io.quarkiverse.queryable.runtime.internal.hibernate;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class HibernateFilterParameters {
    private final Map<String, Map<String, Object>> filters = new LinkedHashMap<>();

    public HibernateFilterParameters() {
    }

    public HibernateFilterParameters(HibernateFilterParameters other) {
        filters.putAll(other.filters);
    }

    public void add(String name, Map<String, ?> parameters) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Hibernate filter name must not be blank");
        }
        Objects.requireNonNull(parameters, "Hibernate filter parameters");
        Map<String, Object> values = new LinkedHashMap<>();
        parameters.forEach((parameter, value) -> {
            if (parameter == null || parameter.isBlank() || value == null) {
                throw new IllegalArgumentException("Hibernate filter parameter names and values must not be null or blank");
            }
            if (value instanceof Collection<?> collection) {
                if (collection.isEmpty()) {
                    throw new IllegalArgumentException("Hibernate filter parameter list must not be empty: " + parameter);
                }
                values.put(parameter, List.copyOf(collection));
            } else {
                values.put(parameter, value);
            }
        });
        if (filters.putIfAbsent(name, Map.copyOf(values)) != null) {
            throw new IllegalStateException("Hibernate filter " + name + " was contributed more than once");
        }
    }

    Map<String, Map<String, Object>> filters() {
        return filters;
    }
}
