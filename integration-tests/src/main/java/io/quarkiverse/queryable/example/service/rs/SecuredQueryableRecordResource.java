package io.quarkiverse.queryable.example.service.rs;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

import io.quarkiverse.queryable.example.model.SecuredQueryableRecord;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkiverse.queryable.runtime.QueryableContext;
import io.quarkiverse.queryable.runtime.QueryableResource;

@QRs("/api/secured-queryable-records")
@RolesAllowed("user")
public class SecuredQueryableRecordResource implements QueryableResource<SecuredQueryableRecord, Long> {
    @Override
    @RolesAllowed("admin")
    public Response get(Long id, QueryableContext<SecuredQueryableRecord, Long> context) {
        return context.proceed();
    }

    @GET
    @Path("/ping")
    public String ping() {
        return "pong";
    }
}
