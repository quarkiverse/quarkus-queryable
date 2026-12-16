package io.quarkiverse.queryable.modelb;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import io.quarkiverse.queryable.runtime.QLike;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
@Table(name = "module_b_records")
@QRs("/test/multimodule/b")
public class ModuleBRecord extends PanacheEntity {
    @QLike
    public String name;
}
