package io.quarkiverse.queryable.runtime;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

public interface QueryableDefaultOperations {
    Response create(Object entity, UriInfo uriInfo);

    Response update(Object id, Object entity, UriInfo uriInfo);

    Response delete(Object id);

    Response get(Object id);
}
