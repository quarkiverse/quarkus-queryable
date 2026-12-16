package io.quarkiverse.queryable.example.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import io.quarkiverse.queryable.runtime.QLike;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
@Table(name = "local_module_records")
@QRs("/test/multimodule/local")
public class LocalModuleRecord extends PanacheEntity {
    @QLike
    public String name;
}
