package org.acme.inventory.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import io.quarkiverse.queryable.runtime.QLike;

@Entity
@FilterDef(name = "CustomItem.names", parameters = @ParamDef(name = "names", type = String.class))
@Filter(name = "CustomItem.names", condition = "name in (:names)")
@FilterDef(name = "CustomItem.contributor", parameters = @ParamDef(name = "name", type = String.class))
@Filter(name = "CustomItem.contributor", condition = "name = :name")
public class CustomItem {
    @Id
    @GeneratedValue
    public Long id;

    @QLike
    public String name;
}
