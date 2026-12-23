package io.quarkiverse.queryable.example.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;

import io.quarkiverse.queryable.runtime.Q;
import io.quarkiverse.queryable.runtime.QLike;
import io.quarkiverse.queryable.runtime.QList;
import io.quarkiverse.queryable.runtime.QOrderBy;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;

@Entity
@Immutable
@Subselect("""
        select j.id as journal_id, j.name as name, sum(e.amount) as balance
        from journals j join ledger_entries e on e.journal_id = j.id
        group by j.id, j.name""")
@Synchronize({ "journals", "ledger_entries" })
@QOrderBy("name asc")
public class JournalBalance extends PanacheEntityBase {

    @Id
    @Column(name = "journal_id")
    @QList
    public Long journalId;

    @QLike
    public String name;

    @Q
    public BigDecimal balance;
}
