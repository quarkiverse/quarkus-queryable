package org.acme.inventory;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.acme.inventory.model.CustomItem;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import io.quarkiverse.queryable.runtime.PostList;
import io.quarkiverse.queryable.runtime.PreUpdate;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkiverse.queryable.runtime.QueryableContext;
import io.quarkiverse.queryable.runtime.QueryableEvent;
import io.quarkiverse.queryable.runtime.QueryableResource;

@ApplicationScoped
@QRs("/api/custom-items")
public class CustomItemResource implements QueryableResource<CustomItem, Long> {
    @Inject
    EntityManager entityManager;

    private final ConcurrentLinkedQueue<String> events = new ConcurrentLinkedQueue<>();

    @Override
    public Response create(CustomItem entity, QueryableContext<CustomItem, Long> context) {
        if ("autonomous".equals(entity.name)) {
            return Response.accepted().build();
        }
        return marked(context.proceed(), "create");
    }

    @Override
    public Response update(Long id, CustomItem entity, QueryableContext<CustomItem, Long> context) {
        return marked(context.proceed(), "update");
    }

    @Override
    public Response delete(Long id, QueryableContext<CustomItem, Long> context) {
        return marked(context.proceed(), "delete");
    }

    @Override
    public Response get(Long id, QueryableContext<CustomItem, Long> context) {
        return marked(context.proceed(), "get");
    }

    @Override
    public Response list(QueryableContext<CustomItem, Long> context) {
        String name = context.getUriInfo().getQueryParameters().getFirst("filter.names");
        if (name != null) {
            context.filter("CustomItem.names", Map.of("names", List.of(name)));
        }
        return marked(context.proceed(), "list");
    }

    @Override
    public void onBefore(QueryableEvent<CustomItem> event) {
        events.add("BEFORE:" + event.operation());
    }

    @PreUpdate
    void beforeUpdate(CustomItem item) {
        events.add("PRE_UPDATE:" + item.name);
    }

    @PostList
    void afterList(List<CustomItem> items) {
        events.add("POST_LIST:" + items.size());
    }

    @GET
    @Path("/events")
    public List<String> events() {
        return List.copyOf(events);
    }

    @GET
    @Path("/ping")
    public String ping() {
        return "pong";
    }

    @GET
    @Path("/groups/{name}/items")
    public List<CustomItem> byName(@PathParam("name") String name) {
        return entityManager.createQuery("select i from CustomItem i where i.name = :name", CustomItem.class)
                .setParameter("name", name).getResultList();
    }

    @POST
    @Path("/upload")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response upload(@RestForm("file") FileUpload file) throws IOException {
        return Response.ok(Files.readString(file.uploadedFile())).build();
    }

    private Response marked(Response response, String operation) {
        return Response.fromResponse(response).header("X-Override", operation).build();
    }
}
