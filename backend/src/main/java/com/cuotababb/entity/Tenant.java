package com.cuotababb.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.*;

@Entity
@Table(name="tenants")
public class Tenant {
	
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name="id")
	private UUID id;
	
	@Column(name="name",nullable = false,length = 120)
	private String name;
	
	@Column(name="slug",nullable = false, unique = true,length = 80)
	private String slug;
	
	@Enumerated(EnumType.STRING)
	@Column(name="status",nullable = false,length = 20)
	private TenantStatus status;
	
	@Column(name="is_demo",nullable = false)
	private boolean isDemo;
	
	@Column(name="first_steps_completed_at",nullable = true)
	private Instant firstStepsCompletedAt;
	
	@CreationTimestamp
	@Column(name="created_at",nullable = false)
	private Instant createdAt;
	
	@UpdateTimestamp
	@Column(name="updated_at",nullable = false)
	private Instant updatedAt;

	protected Tenant() {
		
	}

	public Tenant(String name, String slug, boolean isDemo, Instant firstStepsCompletedAt) {
		super();
		this.name = name;
		this.slug = slug;
		this.status = TenantStatus.ACTIVE;
		this.isDemo = isDemo;
		this.firstStepsCompletedAt = firstStepsCompletedAt;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getSlug() {
		return slug;
	}

	public void setSlug(String slug) {
		this.slug = slug;
	}

	public TenantStatus getStatus() {
		return status;
	}

	public void setStatus(TenantStatus status) {
		this.status = status;
	}

	public boolean isDemo() {
		return isDemo;
	}

	public void setDemo(boolean isDemo) {
		this.isDemo = isDemo;
	}

	public Instant getFirstStepsCompletedAt() {
		return firstStepsCompletedAt;
	}

	public void setFirstStepsCompletedAt(Instant firstStepsCompletedAt) {
		this.firstStepsCompletedAt = firstStepsCompletedAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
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
	
}

