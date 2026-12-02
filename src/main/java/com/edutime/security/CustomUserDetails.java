package com.edutime.security;

import com.edutime.entity.User;
import com.edutime.entity.enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final String email;
    private final String fullName;
    private final String institutionalId;
    private final Role role;
    private final Long departmentId;
    private final String departmentName;
    private final Long cohortId;
    private final String cohortName;
    private final String passwordHash;
    private final boolean active;

    public CustomUserDetails(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.institutionalId = user.getInstitutionalId();
        this.role = user.getRole();
        this.departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;
        this.departmentName = user.getDepartment() != null ? user.getDepartment().getName() : null;
        this.cohortId = user.getCohort() != null ? user.getCohort().getId() : null;
        this.cohortName = user.getCohort() != null ? user.getCohort().getName() : null;
        this.passwordHash = user.getPasswordHash();
        this.active = user.isActive();
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getInstitutionalId() { return institutionalId; }
    public Role getRole() { return role; }
    public Long getDepartmentId() { return departmentId; }
    public String getDepartmentName() { return departmentName; }
    public Long getCohortId() { return cohortId; }
    public String getCohortName() { return cohortName; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
