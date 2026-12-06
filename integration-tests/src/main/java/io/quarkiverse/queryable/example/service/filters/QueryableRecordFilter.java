package io.quarkiverse.queryable.example.service.filters;

import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;

import io.quarkiverse.queryable.example.model.QueryableRecord;
import io.quarkiverse.queryable.runtime.QueryableFilter;
import io.quarkiverse.queryable.runtime.QueryableFilterContext;

@ApplicationScoped
public class QueryableRecordFilter implements QueryableFilter<QueryableRecord> {
    @Override
    public void contribute(QueryableFilterContext<QueryableRecord> context) {
        String team = context.param("test.contributor");
        if (team != null) {
            context.filter("QueryableRecord.contributor", Map.of("team", team));
        }
        if (context.param("test.invalid") != null) {
            context.filter("QueryableRecord.invalidSql", Map.of("value", "x"));
        }
        if (context.param("test.missing") != null) {
            context.filter("QueryableRecord.contributor", Map.of());
        }
        if (context.param("test.unknown") != null) {
            context.filter("QueryableRecord.unknown", Map.of());
        }
    }
}
