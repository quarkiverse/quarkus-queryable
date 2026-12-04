package io.quarkiverse.queryable.example.service.rs;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import io.quarkiverse.queryable.example.model.QueryableRecord;
import io.quarkiverse.queryable.runtime.QueryableEvent;
import io.quarkiverse.queryable.runtime.QueryableRsListener;

@ApplicationScoped
public class QueryableRecordListener implements QueryableRsListener<QueryableRecord> {

    @Inject
    AuditSink auditSink;

    @Override
    public void onBefore(QueryableEvent<QueryableRecord> event) {
        auditSink.add("RECORD:BEFORE:" + event.operation());
    }

    @Override
    public void onAfter(QueryableEvent<QueryableRecord> event) {
        auditSink.add("RECORD:AFTER:" + event.operation());
    }
}
