package io.quarkiverse.queryable.runtime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.PathItem;
import org.eclipse.microprofile.openapi.models.Paths;

import io.quarkus.smallrye.openapi.OpenApiFilter;

@OpenApiFilter(stages = OpenApiFilter.RunStage.RUNTIME_STARTUP)
public class QueryableOpenApiFilter implements OASFilter {

    @Override
    public void filterOpenAPI(OpenAPI openAPI) {
        Paths paths = openAPI.getPaths();
        if (paths == null || paths.getPathItems() == null) {
            return;
        }
        Map<String, String> tags = loadRoutes();
        for (Map.Entry<String, PathItem> entry : paths.getPathItems().entrySet()) {
            entry.getValue().getOperations().forEach((verb, operation) -> {
                String tag = tags.get(verb.name() + " " + normalize(entry.getKey()));
                if (tag != null) {
                    operation.setTags(List.of(tag));
                }
            });
        }
    }

    private Map<String, String> loadRoutes() {
        Map<String, String> routes = new HashMap<>();
        InputStream input = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream("META-INF/queryable/openapi-routes");
        if (input == null) {
            throw new IllegalStateException("Queryable OpenAPI route metadata is missing");
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\t", -1);
                if (parts.length != 3) {
                    throw new IllegalStateException("Invalid Queryable OpenAPI route metadata");
                }
                String path = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
                String tag = new String(Base64.getUrlDecoder().decode(parts[2]), StandardCharsets.UTF_8);
                routes.put(parts[0] + " " + normalize(path), tag);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read Queryable OpenAPI route metadata", e);
        }
        return routes;
    }

    private String normalize(String path) {
        return path.replaceAll("\\{[^{}]+\\}", "{}").replaceAll("/+$", "");
    }
}
