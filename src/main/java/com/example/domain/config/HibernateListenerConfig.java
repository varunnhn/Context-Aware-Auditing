package com.example.domain.config;

import com.example.domain.audit.ContextAwareAuditEventListener;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HibernateListenerConfig {

    private final EntityManagerFactory entityManagerFactory;
    private final ContextAwareAuditEventListener auditEventListener;

    public HibernateListenerConfig(EntityManagerFactory entityManagerFactory,
            ContextAwareAuditEventListener auditEventListener) {
        this.entityManagerFactory = entityManagerFactory;
        this.auditEventListener = auditEventListener;
    }

    @PostConstruct
    public void registerListeners() {
        // 1. Unwrap the JPA EntityManagerFactory to access the underlying native
        // Hibernate SessionFactory
        SessionFactoryImplementor sessionFactory = entityManagerFactory.unwrap(SessionFactoryImplementor.class);

        // 2. Obtain Hibernate's internal EventListenerRegistry service
        EventListenerRegistry registry = sessionFactory
                .getServiceRegistry()
                .getService(EventListenerRegistry.class);

        if (registry != null) {
            // 3. Register your custom listener for POST_COMMIT_INSERT and
            // POST_COMMIT_UPDATE events
            registry.appendListeners(EventType.POST_COMMIT_INSERT, auditEventListener);
            registry.appendListeners(EventType.POST_COMMIT_UPDATE, auditEventListener);
        }
    }
}