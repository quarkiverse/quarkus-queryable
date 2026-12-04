package io.quarkiverse.queryable.example.service.rs;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/manual-queryable-records/unrelated")
@Tag(name = "Unrelated")
public class UnrelatedDocumentationResource {
    @GET
    public String get() {
        return "unrelated";
    }
}
