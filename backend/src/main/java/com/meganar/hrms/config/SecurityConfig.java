package com.meganar.hrms.config;

import com.meganar.hrms.security.CustomUserDetailsService;
import com.meganar.hrms.security.JwtAuthFilter;
import com.meganar.hrms.security.PasswordChangeFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthFilter jwtAuthFilter;
    private final PasswordChangeFilter passwordChangeFilter;

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    public SecurityConfig(CustomUserDetailsService userDetailsService,
                          JwtAuthFilter jwtAuthFilter,
                          PasswordChangeFilter passwordChangeFilter) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthFilter = jwtAuthFilter;
        this.passwordChangeFilter = passwordChangeFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // CONFIDENTIALITY: signup must not be a public route to ADMIN.
                        // Login and the password-reset page stay public; account creation
                        // is an authenticated admin action.
                        .requestMatchers("/api/auth/login", "/api/auth/reset-password").permitAll()
                        // Signup stays reachable so the very first admin can be created on a
                        // fresh install; AuthService enforces admin-only once any user exists.
                        .requestMatchers(HttpMethod.POST, "/api/auth/signup").permitAll()
                        // Creating people is an HR/Admin action: it provisions a login and
                        // emails credentials, so it must not be open to every signed-in user.
                        .requestMatchers(HttpMethod.POST, "/api/employees").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.POST, "/api/employees/*/resend-credentials")
                            .hasAnyRole("ADMIN", "HR")
                        // Reading the employee list/detail exposes salaries and personal
                        // data; editing, deleting, and the TL flag are privileged actions.
                        // Without these, any signed-in employee could read every salary or
                        // even promote themselves to Team Lead via the API.
                        .requestMatchers(HttpMethod.GET, "/api/employees").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.GET, "/api/employees/{id:[0-9]+}")
                            .hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.PUT, "/api/employees/**").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.DELETE, "/api/employees/**").hasAnyRole("ADMIN", "HR")
                        // The name/id lookup feeds dropdowns on shared screens (the TL panel
                        // reuses the attendance page), so leads need it too — but not plain
                        // employees.
                        .requestMatchers(HttpMethod.GET, "/api/employees/lookup")
                            .hasAnyRole("ADMIN", "HR", "TEAM_LEAD", "MANAGER")
                        // Company-wide payroll, reports and the admin dashboard are HR/Admin
                        // only. The Team Lead panel has its own dashboard under /api/teamlead.
                        .requestMatchers("/api/payroll/**").hasAnyRole("ADMIN", "HR")
                        .requestMatchers("/api/reports/**").hasAnyRole("ADMIN", "HR")
                        .requestMatchers("/api/dashboard/**").hasAnyRole("ADMIN", "HR")
                        // Attendance: /me, /check-in, /check-out are personal (any employee).
                        // Marking the team and reading everyone's daily grid, log and history
                        // totals are HR/Admin oversight — not for TLs or plain employees.
                        // Attendance: /me, /check-in, /check-out are personal (any employee).
                        // Marking others present/absent and the roster grid stay HR/Admin.
                        // The read-only log and summary are also visible to Team Leads/Managers.
                        .requestMatchers(HttpMethod.GET, "/api/attendance/daily").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.POST, "/api/attendance/mark").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.GET, "/api/attendance/log")
                            .hasAnyRole("ADMIN", "HR", "TEAM_LEAD", "MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/attendance/summary")
                            .hasAnyRole("ADMIN", "HR", "TEAM_LEAD", "MANAGER")
                        .requestMatchers("/api/audit-logs/**").hasRole("ADMIN")
                        // Mail troubleshooting reveals configuration shape — admins only.
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // Team Lead module: leads and managers, plus HR/Admin for oversight.
                        .requestMatchers("/api/teamlead/**")
                            .hasAnyRole("TEAM_LEAD", "MANAGER", "ADMIN", "HR")
                        .requestMatchers("/api/careers/**").permitAll()
                        .requestMatchers("/api/public/**").permitAll()
                        .requestMatchers("/uploads/**").permitAll()
                        // Only HR / Admin may upload, share, or delete policy documents.
                        .requestMatchers(HttpMethod.POST, "/api/policy-documents/**").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.DELETE, "/api/policy-documents/**").hasAnyRole("ADMIN", "HR")
                        // Employee self-service: every /api/me/** route scopes itself to the
                        // caller server-side (see EmployeeSelfService), so any signed-in
                        // account with an employee record may use it — no role list needed
                        // beyond "authenticated", same as /api/attendance/me.
                        // The board-style endpoints below stay HR/Admin/Team Lead oversight
                        // only, since they list or decide on EVERY employee's request, not
                        // just the caller's own — a plain EMPLOYEE must use /api/me/** instead.
                        .requestMatchers(HttpMethod.GET, "/api/leave-requests", "/api/leave-requests/stats")
                            .hasAnyRole("ADMIN", "HR", "TEAM_LEAD", "MANAGER")
                        .requestMatchers(HttpMethod.POST, "/api/leave-requests/*/approve", "/api/leave-requests/*/reject")
                            .hasAnyRole("ADMIN", "HR", "TEAM_LEAD", "MANAGER")
                        .requestMatchers(HttpMethod.DELETE, "/api/leave-requests/**")
                            .hasAnyRole("ADMIN", "HR", "TEAM_LEAD", "MANAGER")
                        // Employee requests are PRIVATE between the employee and HR — a team
                        // lead must not list, decide, or delete them. HR/Admin only.
                        .requestMatchers(HttpMethod.GET, "/api/employee-requests", "/api/employee-requests/stats")
                            .hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.POST, "/api/employee-requests/*/approve", "/api/employee-requests/*/reject")
                            .hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.DELETE, "/api/employee-requests/**")
                            .hasAnyRole("ADMIN", "HR")
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                // Runs once the principal is known: holds first-login users on the
                // change-password screen no matter which endpoint they call.
                .addFilterAfter(passwordChangeFilter, JwtAuthFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(allowedOrigins.split(",")));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
