package com.example.backend.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "app_users", uniqueConstraints = @UniqueConstraint(name = "uk_app_users_email", columnNames = "email"))
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 254)
	private String email;

	@Column(length = 20)
	private String phone;

	@Column(length = 1000)
	private String specialties;

	@Column(length = 2000)
	private String credentials;

	@Column
	private Integer age;

	@Column(name = "height_cm", precision = 5, scale = 2)
	private java.math.BigDecimal heightCm;

	@Column(name = "weight_kg", precision = 5, scale = 2)
	private java.math.BigDecimal weightKg;

	@Column(length = 1000)
	private String goals;

	@Column(name = "fitness_level", length = 30)
	private String fitnessLevel;

	@Column(name = "photo_url", length = 1000)
	private String photoUrl;

	@Column(name = "notification_preferences", length = 1000)
	private String notificationPreferences;

	@Column(name = "password_hash", nullable = false, length = 100)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Role role;

	@Column(name = "custom_access_role_id")
	private Long customAccessRoleId;

	@Enumerated(EnumType.STRING)
	@Column(name = "role_before_custom", length = 20)
	private Role roleBeforeCustom;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'ACTIVE'")
	private UserStatus status = UserStatus.ACTIVE;

	@Column(nullable = false, columnDefinition = "boolean not null default false")
	private boolean archived;

	@Column(name = "auth_version", nullable = false, columnDefinition = "integer not null default 0")
	private int authVersion;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected User() {
	}

	public User(String name, String email, String passwordHash, Role role) {
		this.name = name;
		this.email = email;
		this.passwordHash = passwordHash;
		this.role = role;
	}

	public String getPhone() {
		return phone;
	}

	public String getSpecialties() { return specialties; }

	public String getCredentials() { return credentials; }
	public Integer getAge() { return age; }
	public java.math.BigDecimal getHeightCm() { return heightCm; }
	public java.math.BigDecimal getWeightKg() { return weightKg; }
	public String getGoals() { return goals; }
	public String getFitnessLevel() { return fitnessLevel; }
	public String getPhotoUrl() { return photoUrl; }
	public String getNotificationPreferences() { return notificationPreferences; }

	public void setSpecialties(String specialties) { this.specialties = specialties; }

	public void setCredentials(String credentials) { this.credentials = credentials; }
	public void setAge(Integer age) { this.age = age; }
	public void setHeightCm(java.math.BigDecimal heightCm) { this.heightCm = heightCm; }
	public void setWeightKg(java.math.BigDecimal weightKg) { this.weightKg = weightKg; }
	public void setGoals(String goals) { this.goals = goals; }
	public void setFitnessLevel(String fitnessLevel) { this.fitnessLevel = fitnessLevel; }
	public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
	public void setNotificationPreferences(String preferences) { this.notificationPreferences = preferences; }

	public User(String name, String email, String passwordHash, Role role, UserStatus status) {
		this(name, email, passwordHash, role);
		this.status = status;
	}

	@PrePersist
	void setCreatedAt() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public Role getRole() {
		return role;
	}

	public Long getCustomAccessRoleId() { return customAccessRoleId; }

	public UserStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public boolean isArchived() {
		return archived;
	}

	public int getAuthVersion() {
		return authVersion;
	}

	public void setName(String name) {
		this.name = name;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
		this.authVersion++;
	}

	public void setRole(Role role) {
		if (this.role != role) {
			this.customAccessRoleId = null;
			this.roleBeforeCustom = null;
		}
		this.role = role;
	}

	public void assignCustomAccessRole(Long customRoleId) {
		if (customAccessRoleId == null) roleBeforeCustom = role;
		customAccessRoleId = customRoleId;
		role = Role.ADMIN;
		authVersion++;
	}

	public Role revokeCustomAccessRole() {
		if (customAccessRoleId == null) return role;
		customAccessRoleId = null;
		role = roleBeforeCustom == null ? Role.CLIENT : roleBeforeCustom;
		roleBeforeCustom = null;
		authVersion++;
		return role;
	}

	public void setStatus(UserStatus status) {
		this.status = status;
	}

	public void revokeSessions() {
		this.authVersion++;
	}

	public void setArchived(boolean archived) {
		this.archived = archived;
	}
}
