package io.quarkiverse.queryable.example.service.rs;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

import io.quarkiverse.queryable.example.model.DefaultQueryableRecord;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkiverse.queryable.runtime.QueryableResource;

@QRs("/api/default-queryable-records")
public class DefaultQueryableRecordResource implements QueryableResource<DefaultQueryableRecord, Long> {

    @GET
    @Path("/ping")
    public String ping() {
        return "pong";
    }
}
