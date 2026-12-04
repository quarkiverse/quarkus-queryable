package io.quarkiverse.queryable.example.model;

import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Table;

import io.quarkiverse.queryable.runtime.Q;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
@Table(name = "queryable_records")
public class QueryableRecord extends PanacheEntity {

    @Q
    public String name;

    public String teamId;

    @Q
    @ElementCollection(fetch = FetchType.LAZY)
    public Set<String> memberships = new LinkedHashSet<>();

    public String uploadedContent;
}
