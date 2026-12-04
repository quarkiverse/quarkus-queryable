package io.quarkiverse.queryable.example.service.rs;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;

import io.quarkiverse.queryable.example.model.ManualQueryableRecord;
import io.quarkiverse.queryable.example.model.QueryableRecord;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkiverse.queryable.runtime.QueryableContext;
import io.quarkiverse.queryable.runtime.QueryableResource;

@QRs("/api/manual-queryable-records")
public class ManualQueryableRecordResource implements QueryableResource<ManualQueryableRecord, Long> {

    @Override
    public Response list(QueryableContext<ManualQueryableRecord, Long> context) {
        return Response.status(500).build();
    }

    @Override
    public Response create(ManualQueryableRecord record, QueryableContext<ManualQueryableRecord, Long> context) {
        return Response.status(500).build();
    }

    @Override
    public Response update(Long id, ManualQueryableRecord record, QueryableContext<ManualQueryableRecord, Long> context) {
        return Response.status(500).build();
    }

    @Override
    public Response delete(Long id, QueryableContext<ManualQueryableRecord, Long> context) {
        return Response.status(500).build();
    }

    @GET
    public Response listRecords() {
        return Response.ok("manual list").build();
    }

    @POST
    public Response createRecord() {
        return Response.ok("manual create").build();
    }

    @PUT
    @Path("/{uuid}")
    public Response updateRecord(@PathParam("uuid") Long id) {
        return Response.ok("manual update " + id).build();
    }

    @DELETE
    @Path("/{uuid}")
    public Response deleteRecord(@PathParam("uuid") Long id) {
        return Response.ok("manual delete " + id).build();
    }

    @GET
    @Path("/{uuid}/developers")
    public Response developers(@PathParam("uuid") Long id) {
        return Response.ok(QueryableRecord.list("teamId = ?1", id.toString())).build();
    }

    @GET
    @Path("/{code: [A-Z]+}")
    public Response byCode(@PathParam("code") String code) {
        return Response.ok("code " + code).build();
    }
}
