package io.quarkiverse.queryable.example.service.rs;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import io.quarkiverse.queryable.example.model.QueryableRecord;
import io.quarkiverse.queryable.runtime.PrePersist;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkiverse.queryable.runtime.QueryableContext;
import io.quarkiverse.queryable.runtime.QueryableResource;

@QRs("/api/queryable-records")
@Tag(name = "Queryable records")
public class QueryableRecordResource implements QueryableResource<QueryableRecord, Long> {

    @Inject
    AuditSink auditSink;

    @Override
    @Operation(summary = "Create a queryable record")
    public Response create(QueryableRecord entity, QueryableContext<QueryableRecord, Long> context) {
        if ("autonomous".equals(entity.name)) {
            return Response.accepted().build();
        }
        String header = context.getHeaders().getHeaderString("X-Custom-Value");
        if (context.getSecurityContext() == null) {
            throw new IllegalStateException("SecurityContext must be available");
        }
        return withHeader(context.proceed(), "X-Queryable-Create", header == null ? "handled" : header);
    }

    @PrePersist
    void beforeCreate(QueryableRecord record) {
        auditSink.add("RESOURCE:PRE_CREATE");
    }

    @Override
    public Response update(Long id, QueryableRecord entity, QueryableContext<QueryableRecord, Long> context) {
        return withHeader(context.proceed(), "X-Queryable-Update", "handled");
    }

    @Override
    public Response delete(Long id, QueryableContext<QueryableRecord, Long> context) {
        return withHeader(context.proceed(), "X-Queryable-Delete", "handled");
    }

    @Override
    public Response get(Long id, QueryableContext<QueryableRecord, Long> context) {
        if (id == -1) {
            context.proceed();
            return context.proceed();
        }
        return withHeader(context.proceed(), "X-Queryable-Get", "handled");
    }

    @Override
    public Response list(QueryableContext<QueryableRecord, Long> context) {
        String team = context.getUriInfo().getQueryParameters().getFirst("test.team");
        if (team != null) {
            context.filter("QueryableRecord.team", Map.of("team", team));
        }
        String ids = context.getUriInfo().getQueryParameters().getFirst("test.ids");
        if (ids != null) {
            context.filter("QueryableRecord.ids", Map.of("ids",
                    Arrays.stream(ids.split(",")).map(String::trim).map(Long::valueOf).toList()));
        }
        return withHeader(context.proceed(), "X-Queryable-List", "handled");
    }

    @POST
    @Path("/upload")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Transactional
    public Response upload(@RestForm("name") String name, @RestForm("file") FileUpload file) throws IOException {
        QueryableRecord record = new QueryableRecord();
        record.name = name;
        record.uploadedContent = Files.readString(file.uploadedFile());
        record.persist();
        auditSink.add("UPLOAD:" + record.id);
        return Response.status(Response.Status.CREATED).entity(record).build();
    }

    private Response withHeader(Response response, String name, String value) {
        return Response.fromResponse(response).header(name, value).build();
    }
}
