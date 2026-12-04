package org.acme.inventory.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class CustomItem {
    @Id
    @GeneratedValue
    public Long id;

    public String name;
}
