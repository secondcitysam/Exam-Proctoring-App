package com.ExamSeure102.auth;



import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static AppUser currentUser(AppUserRepository repo) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) {
            throw new SecurityException("Unauthenticated");
        }
        String username;
        Object p = auth.getPrincipal();
        if (p instanceof UserDetails ud) {
            username = ud.getUsername();
        } else {
            username = auth.getName();
        }
        return repo.findByUsername(username).orElseThrow();
    }

    public static boolean hasRole(AppUser user, String role) {
        return user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }


}
