package com.ExamSeure102.security;

import com.ExamSeure102.auth.AppUserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.stream.Collectors;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwt;
    private final AppUserRepository users;

    public JwtAuthFilter(JwtService jwt, AppUserRepository users) {
        this.jwt = jwt;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String h = req.getHeader(HttpHeaders.AUTHORIZATION);
            if (h != null && h.startsWith("Bearer ")) {
                String token = h.substring(7);
                try {
                    String username = jwt.subject(token);
                    var user = users.findByUsername(username).orElse(null);
                    if (user != null) {
                        var authorities = user.getRoles().stream()
                                .map(r -> {
                                    String n = r.getName();
                                    String roleName = (n != null && n.startsWith("ROLE_")) ? n : "ROLE_" + n;
                                    return new SimpleGrantedAuthority(roleName);
                                })
                                .collect(Collectors.toList());

                        var auth = new UsernamePasswordAuthenticationToken(user, null, authorities);
                        SecurityContextHolder.getContext().setAuthentication(auth);
                        System.out.println("[JWT] OK token for " + username + " roles=" + authorities);
                    } else {
                        System.out.println("[JWT] User not found for subject: " + username);
                    }
                } catch (Exception ex) {
                    System.out.println("[JWT] Invalid token: " + ex.getMessage());
                }
            }
        }
        chain.doFilter(req, res);
    }
}
