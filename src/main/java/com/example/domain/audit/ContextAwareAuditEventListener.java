package com.example.domain.audit;

import org.hibernate.event.spi.PostCommitInsertEventListener;
import org.hibernate.event.spi.PostCommitUpdateEventListener;
import org.hibernate.event.spi.PostInsertEvent;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.persister.entity.EntityPersister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
public class ContextAwareAuditEventListener implements PostCommitInsertEventListener, PostCommitUpdateEventListener {

    private static final Logger log = LoggerFactory.getLogger(ContextAwareAuditEventListener.class);
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public ContextAwareAuditEventListener(@Autowired(required = false) KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // --- SUCCESSFUL COMMIT HANDLERS ---

    @Override
    public void onPostInsert(PostInsertEvent event) {
        emitAuditLog(event.getEntity().getClass().getSimpleName(), event.getId(), "CREATE", "SUCCESS", null);
    }

    @Override
    public void onPostUpdate(PostUpdateEvent event) {
        emitAuditLog(event.getEntity().getClass().getSimpleName(), event.getId(), "UPDATE", "SUCCESS", null);
    }

    // --- FAILED COMMIT HANDLERS ---

    @Override
    public void onPostInsertCommitFailed(PostInsertEvent event) {
        log.warn("Database INSERT commit failed for entity [{}] with ID [{}]",
                event.getEntity().getClass().getSimpleName(), event.getId());

        emitAuditLog(event.getEntity().getClass().getSimpleName(),
                event.getId(),
                "CREATE",
                "FAILED",
                "Database transaction rolled back or constraint violation occurred during insertion.");
    }

    @Override
    public void onPostUpdateCommitFailed(PostUpdateEvent event) {
        log.warn("Database UPDATE commit failed for entity [{}] with ID [{}]",
                event.getEntity().getClass().getSimpleName(), event.getId());

        emitAuditLog(event.getEntity().getClass().getSimpleName(),
                event.getId(),
                "UPDATE",
                "FAILED",
                "Database transaction rolled back or optimistic locking failure occurred during update.");
    }

    // --- CORE AUDIT EMITTER ---

    private void emitAuditLog(String tableName, Object entityId, String action, String status, String failureReason) {
        // 1. Extract WHO from SecurityContextHolder on active request thread
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String userId = (auth != null && auth.isAuthenticated()) ? auth.getName() : "SYSTEM";

        // 2. Construct Payload
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", Instant.now().toString());
        payload.put("userId", userId);
        payload.put("tableName", tableName);
        payload.put("entityId", entityId != null ? entityId : "UNASSIGNED");
        payload.put("action", action);
        payload.put("status", status); // SUCCESS vs FAILED

        if (failureReason != null) {
            payload.put("failureReason", failureReason);
        }

        log.info("AUDIT LOG GENERATE {}", payload);

        // 3. Asynchronously publish to Kafka audit topic
        if (kafkaTemplate != null) {
            kafkaTemplate.send("entity-audit-events", String.valueOf(entityId), payload);

        } else {
            log.debug("KafkaTemplate bean not present. Skipping kafka dispatch.");
        }

    }

    @Override
    public boolean requiresPostCommitHandling(EntityPersister persister) {
        return true; // Strictly wait for post-commit phase
    }
}