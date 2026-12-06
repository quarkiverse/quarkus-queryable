package org.acme.inventory;

import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;

import org.acme.inventory.model.CustomItem;

import io.quarkiverse.queryable.runtime.QueryableFilter;
import io.quarkiverse.queryable.runtime.QueryableFilterContext;

@ApplicationScoped
public class CustomItemFilter implements QueryableFilter<CustomItem> {
    @Override
    public void contribute(QueryableFilterContext<CustomItem> context) {
        String name = context.param("filter.contributor");
        if (name != null) {
            context.filter("CustomItem.contributor", Map.of("name", name));
        }
    }
}
