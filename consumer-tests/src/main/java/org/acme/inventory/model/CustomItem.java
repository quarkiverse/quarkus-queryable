package org.acme.inventory.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

import io.quarkiverse.queryable.runtime.QLike;

@Entity
public class CustomItem {
    @Id
    @GeneratedValue
    public Long id;

    @QLike
    public String name;
}
