package com.rental.entity;

import java.util.HashSet;

import java.util.Set;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "users")
public class User {
	
	    @Id
	    @GeneratedValue(strategy = GenerationType.IDENTITY)
	    private Long id;

	    private String firstName;

	    private String lastName;

	    @Column(unique = true)
	    private String email;

	    private String password;

	    private boolean verified;

	    @ElementCollection(fetch = FetchType.EAGER)
	    @Enumerated(EnumType.STRING)
	    private Set<Role> roles = new HashSet<>();
	    
	    @ManyToMany(fetch = FetchType.EAGER)
	    @JoinTable(
	        name = "sec_user_roles",
	        joinColumns = @JoinColumn(name = "user_id"),
	        inverseJoinColumns = @JoinColumn(name = "role_id")
	    )
	    private Set<AppRole> dynRoles = new HashSet<>();
	    
	    @Column(name = "two_factor_enabled", nullable = false)
	    private boolean twoFactorEnabled = false;

	    /**
	     * This is the final shared secret after 2FA is confirmed.
	     * Stored Base32, used to verify TOTP every login.
	     */
	    @Column(name = "two_factor_secret")
	    private String twoFactorSecret;

	    /**
	     * During setup we generate a temp secret + QR. We only "promote"
	     * it to twoFactorSecret after user confirms with the first TOTP code.
	     * After confirmation we null this out.
	     */
	    @Column(name = "two_factor_temp_secret")
	    private String twoFactorTempSecret;


       private String imageUrl; // Optional, and for the User's Profile Picture

		public Long getId() {
			return id;
		}

		public void setId(Long id) {
			this.id = id;
		}

		public String getFirstName() {
			return firstName;
		}

		public void setFirstName(String firstName) {
			this.firstName = firstName;
		}

		public String getLastName() {
			return lastName;
		}

		public void setLastName(String lastName) {
			this.lastName = lastName;
		}

		public String getEmail() {
			return email;
		}

		public void setEmail(String email) {
			this.email = email;
		}

		public String getPassword() {
			return password;
		}

		public void setPassword(String password) {
			this.password = password;
		}

		public boolean isVerified() {
			return verified;
		}

		public void setVerified(boolean verified) {
			this.verified = verified;
		}

		public Set<Role> getRoles() {
			return roles;
		}

		public void setRoles(Set<Role> roles) {
			this.roles = roles;
		}

		public Set<AppRole> getDynRoles() {
			return dynRoles;
		}

		public void setDynRoles(Set<AppRole> dynRoles) {
			this.dynRoles = dynRoles;
		}

		public boolean isTwoFactorEnabled() {
			return twoFactorEnabled;
		}

		public void setTwoFactorEnabled(boolean twoFactorEnabled) {
			this.twoFactorEnabled = twoFactorEnabled;
		}

		public String getTwoFactorSecret() {
			return twoFactorSecret;
		}

		public void setTwoFactorSecret(String twoFactorSecret) {
			this.twoFactorSecret = twoFactorSecret;
		}

		public String getTwoFactorTempSecret() {
			return twoFactorTempSecret;
		}

		public void setTwoFactorTempSecret(String twoFactorTempSecret) {
			this.twoFactorTempSecret = twoFactorTempSecret;
		}
	
		}

		public String getImageUrl() {
			return imageUrl;
		}

		public void setImageUrl(String imageUrl) {
			this.imageUrl = imageUrl;
		}
}