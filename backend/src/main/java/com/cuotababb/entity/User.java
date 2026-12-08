package com.cuotababb.entity;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.*;

@Entity
@Table(name="users")
public class User {
	
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name="id")
	private UUID id;
	
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;
	
	
	@Column(name="name",nullable = false,length = 120)
	private String name;
	
	@Column(name="email",nullable = false, unique = true,length = 255)
	private String email;
	
	@Column(name="password_hash",nullable = false,length = 255)
	private String passwordHash;
	
	@Enumerated(EnumType.STRING)
	@Column(name="role",nullable = false,length = 20)
	private UserRole role;
	
	@Enumerated(EnumType.STRING)
	@Column(name="status",nullable = false,length = 20)
	private UserStatus status;
	
	@Column(name="last_login_at",nullable = true)
	private Instant lastLoginAt;
	
	@CreationTimestamp
	@Column(name="created_at",nullable = false)
	private Instant createdAt;
	
	@UpdateTimestamp
	@Column(name="updated_at",nullable = false)
	private Instant updatedAt;

	protected User() {
		
	}

	public User(Tenant tenant, String name, String email, String passwordHash, UserRole role) {
		super();
		this.tenant = tenant;
		this.name = name;
		this.email = email;
		this.passwordHash = passwordHash;
		this.role = role;
		this.status = UserStatus.ACTIVE;
	}

	public Tenant getTenant() {
		return tenant;
	}

	public void setTenant(Tenant tenant) {
		this.tenant = tenant;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public UserRole getRole() {
		return role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}

	public UserStatus getStatus() {
		return status;
	}

	public void setStatus(UserStatus status) {
		this.status = status;
	}

	public Instant getLastLoginAt() {
		return lastLoginAt;
	}

	public void setLastLoginAt(Instant lastLoginAt) {
		this.lastLoginAt = lastLoginAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	
	@PrePersist
	@PreUpdate
	private void normalizeEmail() {
	    if (email != null) {
	        email = email.trim().toLowerCase(Locale.ROOT);
	    }
	}
	
}

