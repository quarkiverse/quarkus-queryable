package io.quarkiverse.queryable.example.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;

@Entity
@Table(name = "journals")
public class Journal extends PanacheEntityBase {

    @Id
    public Long id;

    public String name;
}
