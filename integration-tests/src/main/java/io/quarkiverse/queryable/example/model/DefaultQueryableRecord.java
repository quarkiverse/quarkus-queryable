package io.quarkiverse.queryable.example.model;

import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;

import io.quarkiverse.queryable.runtime.Q;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
public class DefaultQueryableRecord extends PanacheEntity {
    @Q
    public String name;

    @ElementCollection
    public Set<String> memberships = new LinkedHashSet<>();
}
