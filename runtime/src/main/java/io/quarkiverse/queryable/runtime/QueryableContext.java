package io.quarkiverse.queryable.runtime;

import java.util.Map;

import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;

import io.quarkiverse.queryable.runtime.internal.hibernate.HibernateFilterParameters;

/**
 * The current operation and its default REST Data implementation.
 */
public final class QueryableContext<Entity, ID> {

    private final QueryableEngine engine;
    private final Class<Entity> entityType;
    private final QueryableOperation operation;
    private final Entity entity;
    private final ID id;
    private final UriInfo uriInfo;
    private final HttpHeaders headers;
    private final SecurityContext securityContext;
    private final QueryableDefaultOperations defaults;
    private final HibernateFilterParameters filters = new HibernateFilterParameters();
    private boolean proceeded;

    QueryableContext(QueryableEngine engine, Class<Entity> entityType, QueryableOperation operation,
            Entity entity, ID id, UriInfo uriInfo, HttpHeaders headers, SecurityContext securityContext,
            QueryableDefaultOperations defaults) {
        this.engine = engine;
        this.entityType = entityType;
        this.operation = operation;
        this.entity = entity;
        this.id = id;
        this.uriInfo = uriInfo;
        this.headers = headers;
        this.securityContext = securityContext;
        this.defaults = defaults;
    }

    public QueryableOperation getOperation() {
        return operation;
    }

    public Entity getEntity() {
        return entity;
    }

    public ID getId() {
        return id;
    }

    public UriInfo getUriInfo() {
        return uriInfo;
    }

    public HttpHeaders getHeaders() {
        return headers;
    }

    public SecurityContext getSecurityContext() {
        return securityContext;
    }

    /**
     * Adds a Hibernate filter to the default list and its filtered count.
     */
    public void filter(String name, Map<String, ?> parameters) {
        if (operation != QueryableOperation.LIST || proceeded) {
            throw new IllegalStateException("Hibernate filters can only be added before proceeding with a list");
        }
        filters.add(name, parameters);
    }

    /**
     * Executes the standard Queryable/REST Data implementation for this operation.
     */
    public Response proceed() {
        if (proceeded) {
            throw new IllegalStateException("The default operation has already been executed");
        }
        proceeded = true;
        return switch (operation) {
            case CREATE -> defaults.create(entity, uriInfo);
            case UPDATE -> defaults.update(id, entity, uriInfo);
            case DELETE -> defaults.delete(id);
            case FETCH -> defaults.get(id);
            case LIST -> engine.list(entityType, uriInfo, filters);
        };
    }
}
