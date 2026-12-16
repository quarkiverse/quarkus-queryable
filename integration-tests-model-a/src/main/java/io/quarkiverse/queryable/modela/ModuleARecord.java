package io.quarkiverse.queryable.modela;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import io.quarkiverse.queryable.runtime.QLike;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
@Table(name = "module_a_records")
@QRs("/test/multimodule/a")
public class ModuleARecord extends PanacheEntity {
    @QLike
    public String name;
}
