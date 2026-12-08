package com.cuotababb.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;

@Entity
@Table(name="refresh_tokens")
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name="id")
	private UUID id;
	
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
	private User user;
	
	@Column(name="token_hash",nullable = false,length = 255,unique = true)
	private String tokenHash;
	
	@Column(name="expires_at",nullable = false)
	private Instant expiresAt;
	
	@Column(name="revoked_at",nullable = true)
	private Instant revokedAt;
	
	@CreationTimestamp
	@Column(name="created_at",nullable = false)
	private Instant createdAt;
	
	@Column(name="last_used_at",nullable = true)
	private Instant lastUsedAt;
	
	@ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "replaced_by_token_id", nullable = true)
	private RefreshToken replacedByToken;
	
	protected RefreshToken(){
		
	}

	public RefreshToken(User user, String tokenHash, Instant expiresAt) {
		super();
		this.user = user;
		this.tokenHash = tokenHash;
		this.expiresAt = expiresAt;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public void setTokenHash(String tokenHash) {
		this.tokenHash = tokenHash;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public void setExpiresAt(Instant expiresAt) {
		this.expiresAt = expiresAt;
	}

	public Instant getRevokedAt() {
		return revokedAt;
	}

	public void setRevokedAt(Instant revokedAt) {
		this.revokedAt = revokedAt;
	}

	public Instant getLastUsedAt() {
		return lastUsedAt;
	}

	public void setLastUsedAt(Instant lastUsedAt) {
		this.lastUsedAt = lastUsedAt;
	}

	public RefreshToken getReplacedByToken() {
		return replacedByToken;
	}

	public void setReplacedByToken(RefreshToken replacedByToken) {
		this.replacedByToken = replacedByToken;
	}

	public UUID getId() {
		return id;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
	
	
}
