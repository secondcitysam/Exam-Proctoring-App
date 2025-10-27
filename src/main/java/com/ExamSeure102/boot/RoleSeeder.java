package com.ExamSeure102.boot;

import com.ExamSeure102.auth.Role;
import com.ExamSeure102.auth.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Seeds default roles (ADMIN, STUDENT) at application startup.
 */
@Configuration
public class RoleSeeder {

    private final RoleRepository roles;

    // ✅ Constructor injection instead of @RequiredArgsConstructor
    public RoleSeeder(RoleRepository roles) {
        this.roles = roles;
    }

    @Bean
    CommandLineRunner seedRoles() {
        return args -> {
            ensure("ADMIN");
            ensure("STUDENT");
        };
    }

    private void ensure(String name) {
        roles.findByName(name).orElseGet(() -> {
            Role r = new Role();
            r.setName(name);
            return roles.save(r);
        });
    }
}
