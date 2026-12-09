package com.example.domain.audit;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.example.domain.model.UserProfile;
import com.example.domain.repository.UserProfileRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

@RestController
public class AuditStreamController {

    private final ConcurrentLinkedDeque<String> recentLogs = new ConcurrentLinkedDeque<>();
    private final UserProfileRepository userProfileRepository;

    public AuditStreamController(UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    @KafkaListener(topics = "entity-audit-events", groupId = "lenovo-tab-bridge")
    public void consumeAuditEvent(String message) {
        String entry = "[" + Instant.now() + "] " + message; // The WHEN
        recentLogs.addFirst(entry);
        if (recentLogs.size() > 100) {
            recentLogs.removeLast();
        }
    }

    @GetMapping("/api/audits")
    public List<String> getAuditsJson() {
        return new ArrayList<>(recentLogs);
    }

    @GetMapping(value = "/audits", produces = "text/html")
    public String getAuditsDashboard() {
        StringBuilder html = new StringBuilder(
                """
                        <!DOCTYPE html>
                        <html>
                        <head>
                            <meta name="viewport" content="width=device-width, initial-scale=1">
                            <meta http-equiv="refresh" content="3">
                            <title>Kafka Audit Stream</title>
                            <style>
                                body { font-family: monospace; background: #111; color: #0f0; padding: 16px; }
                                .log { background: #1e1e1e; padding: 10px; margin-bottom: 8px; border-left: 3px solid #0f0; word-break: break-all; }
                            </style>
                        </head>
                        <body>
                            <h2>Live CDC Audit Stream (Auto-refreshes every 3s)</h2>
                        """);

        if (recentLogs.isEmpty()) {
            html.append("<p>No audit events captured yet.</p>");
        } else {
            for (String log : recentLogs) {
                html.append("<div class='log'>").append(log).append("</div>");
            }
        }
        html.append("</body></html>");
        return html.toString();
    }

    // Quick trigger endpoint so you can test live inserts from your tablet or
    // browser
}