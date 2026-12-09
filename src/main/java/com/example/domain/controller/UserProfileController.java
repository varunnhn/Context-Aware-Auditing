package com.example.domain.controller;

import com.example.domain.model.UserProfile;
import com.example.domain.repository.UserProfileRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {

    private final UserProfileRepository repository;

    public UserProfileController(UserProfileRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public UserProfile createUser(@RequestParam String username, @RequestParam String email) {
        return repository.save(new UserProfile(username, email, "PENDING"));
    }

    @PutMapping("/{id}/email")
    public UserProfile updateEmail(@PathVariable Long id, @RequestParam String newEmail) {
        UserProfile user = repository.findById(id).orElseThrow();
        user.setEmail(newEmail);
        return repository.save(user); // Triggers UPDATE transaction
    }
}
