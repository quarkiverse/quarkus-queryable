package io.quarkiverse.queryable.example.model;

import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Table;

import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import io.quarkiverse.queryable.runtime.Q;
import io.quarkiverse.queryable.runtime.QFilter;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
@Table(name = "queryable_records")
@FilterDef(name = "QueryableRecord.team", parameters = @ParamDef(name = "team", type = String.class))
@Filter(name = "QueryableRecord.team", condition = "teamId = :team")
@QFilter(name = "QueryableRecord.team", queryParam = "mapped.team", filterParam = "team")
@FilterDef(name = "QueryableRecord.ids", parameters = @ParamDef(name = "ids", type = Long.class))
@Filter(name = "QueryableRecord.ids", condition = "id in (:ids)")
@FilterDef(name = "QueryableRecord.contributor", parameters = @ParamDef(name = "team", type = String.class))
@Filter(name = "QueryableRecord.contributor", condition = "teamId = :team")
@FilterDef(name = "QueryableRecord.invalidSql", parameters = @ParamDef(name = "value", type = String.class))
@Filter(name = "QueryableRecord.invalidSql", condition = "missing_test_column = :value")
public class QueryableRecord extends PanacheEntity {

    @Q
    public String name;

    public String teamId;

    @Q
    @ElementCollection(fetch = FetchType.LAZY)
    public Set<String> memberships = new LinkedHashSet<>();

    public String uploadedContent;
}
