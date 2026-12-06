package io.quarkiverse.queryable.runtime.internal.hibernate;

import java.time.DateTimeException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.persistence.EntityManager;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.MultivaluedMap;

import org.hibernate.Session;
import org.hibernate.engine.spi.FilterDefinition;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.metamodel.mapping.JdbcMapping;

import io.quarkiverse.queryable.runtime.QFilter;
import io.quarkiverse.queryable.runtime.QOption;

public final class HibernateFilterScope implements AutoCloseable {
    private final Session session;
    private final List<String> enabled = new ArrayList<>();

    private HibernateFilterScope(Session session) {
        this.session = session;
    }

    public static HibernateFilterScope open(EntityManager entityManager, Class<?> entityType,
            MultivaluedMap<String, String> parameters, HibernateFilterParameters contributedFilters) {
        QFilter[] mappings = entityType.getAnnotationsByType(QFilter.class);
        if (mappings.length == 0 && contributedFilters.filters().isEmpty()) {
            return new HibernateFilterScope(null);
        }

        Session session = entityManager.unwrap(Session.class);
        SessionFactoryImplementor factory = entityManager.getEntityManagerFactory()
                .unwrap(SessionFactoryImplementor.class);
        Map<String, Map<String, Object>> values = new LinkedHashMap<>();
        Map<String, FilterDefinition> definitions = new LinkedHashMap<>();
        Map<String, String> configuredParameters = new LinkedHashMap<>();
        Set<String> parameterlessFilters = new HashSet<>();
        for (QFilter mapping : mappings) {
            if (mapping.name().isBlank() || mapping.queryParam().isBlank()) {
                throw new IllegalStateException("@QFilter name and queryParam must not be blank on " + entityType.getName());
            }
            if (!hasFilter(entityType, mapping.name())) {
                throw new IllegalStateException("No Hibernate @Filter named " + mapping.name()
                        + " on " + entityType.getName());
            }
            FilterDefinition definition = factory.getFilterDefinition(mapping.name());
            if (definition == null) {
                throw new IllegalStateException("No Hibernate @FilterDef named " + mapping.name());
            }
            boolean withoutParameters = false;
            for (QOption option : mapping.options()) {
                if (option != QOption.WITHOUT_PARAMETERS) {
                    throw new IllegalStateException("@QFilter " + mapping.name() + " does not support " + option);
                }
                withoutParameters = true;
            }
            if (withoutParameters) {
                if (!mapping.filterParam().isBlank()) {
                    throw new IllegalStateException("@QFilter " + mapping.name()
                            + " must not specify filterParam with WITHOUT_PARAMETERS");
                }
                if (definitions.containsKey(mapping.name())) {
                    throw new IllegalStateException("Multiple mappings for parameterless Hibernate filter " + mapping.name());
                }
                for (String required : definition.getParameterNames()) {
                    if (definition.getParameterResolver(required) == null) {
                        throw new IllegalStateException("Hibernate filter " + mapping.name()
                                + " requires parameter " + required + " and cannot use WITHOUT_PARAMETERS");
                    }
                }
                parameterlessFilters.add(mapping.name());
                definitions.put(mapping.name(), definition);
                if (parameters.containsKey(mapping.queryParam())) {
                    values.put(mapping.name(), new LinkedHashMap<>());
                }
                continue;
            }
            if (parameterlessFilters.contains(mapping.name())) {
                throw new IllegalStateException("Multiple mappings for parameterless Hibernate filter " + mapping.name());
            }
            if (mapping.filterParam().isBlank()) {
                throw new IllegalStateException("@QFilter " + mapping.name() + " requires filterParam");
            }
            JdbcMapping jdbcMapping = definition.getParameterJdbcMapping(mapping.filterParam());
            if (jdbcMapping == null) {
                throw new IllegalStateException("No parameter " + mapping.filterParam()
                        + " in Hibernate filter " + mapping.name());
            }
            String key = mapping.name() + "\0" + mapping.filterParam();
            if (configuredParameters.putIfAbsent(key, mapping.queryParam()) != null) {
                throw new IllegalStateException("Duplicate mapping for " + mapping.name() + "." + mapping.filterParam());
            }
            definitions.put(mapping.name(), definition);
            String raw = parameters.getFirst(mapping.queryParam());
            if (raw != null) {
                try {
                    if (jdbcMapping.getJavaTypeDescriptor().getJavaTypeClass() == Boolean.class
                            && !raw.equalsIgnoreCase("true") && !raw.equalsIgnoreCase("false")) {
                        throw new IllegalArgumentException("Expected true or false");
                    }
                    Object value = jdbcMapping.getJavaTypeDescriptor().fromString(raw);
                    values.computeIfAbsent(mapping.name(), ignored -> new LinkedHashMap<>())
                            .put(mapping.filterParam(), value);
                } catch (IllegalArgumentException | DateTimeException exception) {
                    throw new BadRequestException("Invalid value for query parameter " + mapping.queryParam(), exception);
                }
            }
        }
        for (Map.Entry<String, Map<String, Object>> entry : contributedFilters.filters().entrySet()) {
            if (!hasFilter(entityType, entry.getKey())) {
                throw new IllegalStateException("No Hibernate @Filter named " + entry.getKey()
                        + " on " + entityType.getName());
            }
            FilterDefinition definition = factory.getFilterDefinition(entry.getKey());
            if (definition == null) {
                throw new IllegalStateException("No Hibernate @FilterDef named " + entry.getKey());
            }
            definitions.put(entry.getKey(), definition);
            if (values.putIfAbsent(entry.getKey(), entry.getValue()) != null) {
                throw new IllegalStateException("Hibernate filter " + entry.getKey()
                        + " was contributed and activated by a query parameter");
            }
        }
        for (Map.Entry<String, Map<String, Object>> entry : values.entrySet()) {
            FilterDefinition definition = definitions.get(entry.getKey());
            for (String required : definition.getParameterNames()) {
                if (!entry.getValue().containsKey(required) && definition.getParameterResolver(required) == null) {
                    String queryParam = configuredParameters.get(entry.getKey() + "\0" + required);
                    if (queryParam == null && contributedFilters.filters().containsKey(entry.getKey())) {
                        throw new IllegalStateException("Missing parameter " + required
                                + " for contributed Hibernate filter " + entry.getKey());
                    }
                    if (queryParam == null) {
                        throw new IllegalStateException("No @QFilter mapping for parameter "
                                + required + " in " + entry.getKey());
                    }
                    throw new BadRequestException("Missing query parameter " + queryParam);
                }
            }
            if (session.getEnabledFilter(entry.getKey()) != null) {
                throw new IllegalStateException("Hibernate filter " + entry.getKey()
                        + " is already enabled on this session");
            }
        }

        HibernateFilterScope scope = new HibernateFilterScope(session);
        try {
            for (Map.Entry<String, Map<String, Object>> entry : values.entrySet()) {
                org.hibernate.Filter filter = session.enableFilter(entry.getKey());
                scope.enabled.add(entry.getKey());
                entry.getValue().forEach((name, value) -> {
                    if (value instanceof Collection<?> collection) {
                        filter.setParameterList(name, collection);
                    } else {
                        filter.setParameter(name, value);
                    }
                });
                filter.validate();
            }
            return scope;
        } catch (RuntimeException | Error failure) {
            scope.close();
            throw failure;
        }
    }

    private static boolean hasFilter(Class<?> entityType, String name) {
        for (Class<?> type = entityType; type != null && type != Object.class; type = type.getSuperclass()) {
            for (org.hibernate.annotations.Filter filter : type
                    .getDeclaredAnnotationsByType(org.hibernate.annotations.Filter.class)) {
                if (filter.name().equals(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void close() {
        for (int i = enabled.size() - 1; i >= 0; i--) {
            session.disableFilter(enabled.get(i));
        }
    }
}
