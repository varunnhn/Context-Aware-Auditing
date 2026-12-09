package com.example.domain.audit;

import com.example.domain.model.UserProfile;
import com.example.domain.repository.UserProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
class AuditListenerIntegrationTest {

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Test
    @WithMockUser(username = "varun_h") // Simulates authenticated user in SecurityContext
    void testAuditLogTriggerOnPostCommit() {
        UserProfile user = new UserProfile();
        user.setUsername("Varun");
        user.setEmail("varun@example.com");

        // Executes save and forces a physical database commit
        userProfileRepository.save(user);

        // Check your terminal logs for:
        // AUDIT LOG GENERATED: {timestamp=..., userId=varun_h, tableName=UserProfile,
        // action=CREATE, status=SUCCESS}
    }
}