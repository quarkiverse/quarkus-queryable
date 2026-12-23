package io.quarkiverse.queryable.example.service.rs;

import jakarta.ws.rs.core.Response;

import io.quarkiverse.queryable.example.model.JournalBalance;
import io.quarkiverse.queryable.runtime.QRs;
import io.quarkiverse.queryable.runtime.QueryableContext;
import io.quarkiverse.queryable.runtime.QueryableResource;

@QRs("/api/journal-balances")
public class JournalBalanceResource implements QueryableResource<JournalBalance, Long> {

    @Override
    public Response create(JournalBalance entity, QueryableContext<JournalBalance, Long> context) {
        return Response.status(Response.Status.METHOD_NOT_ALLOWED).build();
    }

    @Override
    public Response update(Long id, JournalBalance entity, QueryableContext<JournalBalance, Long> context) {
        return Response.status(Response.Status.METHOD_NOT_ALLOWED).build();
    }

    @Override
    public Response delete(Long id, QueryableContext<JournalBalance, Long> context) {
        return Response.status(Response.Status.METHOD_NOT_ALLOWED).build();
    }
}
