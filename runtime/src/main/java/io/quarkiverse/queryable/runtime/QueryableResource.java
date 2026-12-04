package io.quarkiverse.queryable.runtime;

import jakarta.ws.rs.core.Response;

/**
 * CRUD operations which can be customized for a {@link QRs}-annotated resource.
 *
 * <p>
 * Each default implementation delegates to {@link QueryableContext#proceed()}.
 */
public interface QueryableResource<Entity, ID> extends QueryableRsListener<Entity> {

    default Response create(Entity entity, QueryableContext<Entity, ID> context) {
        return context.proceed();
    }

    default Response update(ID id, Entity entity, QueryableContext<Entity, ID> context) {
        return context.proceed();
    }

    default Response delete(ID id, QueryableContext<Entity, ID> context) {
        return context.proceed();
    }

    default Response get(ID id, QueryableContext<Entity, ID> context) {
        return context.proceed();
    }

    default Response list(QueryableContext<Entity, ID> context) {
        return context.proceed();
    }
}
