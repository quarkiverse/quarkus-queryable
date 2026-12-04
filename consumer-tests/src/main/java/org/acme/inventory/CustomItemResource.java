package org.acme.inventory;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

import org.acme.inventory.model.CustomItem;

import io.quarkiverse.queryable.runtime.QRs;
import io.quarkiverse.queryable.runtime.QueryableContext;
import io.quarkiverse.queryable.runtime.QueryableResource;

@QRs("/api/custom-items")
public class CustomItemResource implements QueryableResource<CustomItem, Long> {
    @Override
    public Response delete(Long id, QueryableContext<CustomItem, Long> context) {
        return context.proceed();
    }

    @GET
    @Path("/ping")
    public String ping() {
        return "pong";
    }
}
