package com.rental.entity;

import com.rental.enums.LicenseType;
import com.rental.enums.USState;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

@Entity
@Table(name = "drivers")
public class Driver {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String firstName;

    @Column(nullable = false, length = 50)
    private String lastName;

    @Column(nullable = false, unique = true, length = 20)
    private String phoneNumber;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private USState state;

    @Column(nullable = false, unique = true, length = 20)
    private String licenseNumber;

    @Column(nullable = false)
    private LocalDate licenseExpiryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LicenseType licenseType;

    @Column(unique = true,nullable = false)
    private Long vehicleId;

    @Column(nullable = false)
    private LocalDate joiningDate;

    private boolean isActive;

//    @OneToMany(mappedBy = "driver", cascade = CascadeType.ALL,orphanRemoval = true)
//    @JsonManagedReference
//    private List<DriverAvailability> driverAvailabilities;
//
//    @JsonManagedReference
//    @OneToMany(mappedBy = "driver", cascade = CascadeType.ALL,orphanRemoval = true)
//    private List<DriverUnavailability> driverUnavailabilities;
    
    @OneToMany(mappedBy = "driver", cascade = CascadeType.ALL, orphanRemoval = true,fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<DriverAvailability> driverAvailabilities = new ArrayList<>();

    @OneToMany(mappedBy = "driver", cascade = CascadeType.ALL, orphanRemoval = true,fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<DriverUnavailability> driverUnavailabilities = new ArrayList<>();
    
    
//    @OneToMany(mappedBy = "driver", fetch = FetchType.EAGER) // Keep EAGER if necessary
//    @Fetch(FetchMode.SUBSELECT) // Add this annotation
//    private List<DriverAvailability> driverAvailabilities;
//
//    @OneToMany(mappedBy = "driver", fetch = FetchType.EAGER) // Keep EAGER if necessary
//    @Fetch(FetchMode.SUBSELECT) // Add this annotation
//    private List<DriverUnavailability> driverUnavailabilities;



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

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public void setPhoneNumber(String phoneNumber) {
		this.phoneNumber = phoneNumber;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public USState getState() {
		return state;
	}

	public void setState(USState state) {
		this.state = state;
	}

	public String getLicenseNumber() {
		return licenseNumber;
	}

	public void setLicenseNumber(String licenseNumber) {
		this.licenseNumber = licenseNumber;
	}

	public LocalDate getLicenseExpiryDate() {
		return licenseExpiryDate;
	}

	public void setLicenseExpiryDate(LocalDate licenseExpiryDate) {
		this.licenseExpiryDate = licenseExpiryDate;
	}

	public LicenseType getLicenseType() {
		return licenseType;
	}

	public void setLicenseType(LicenseType licenseType) {
		this.licenseType = licenseType;
	}

	public Long getVehicleId() {
		return vehicleId;
	}

	public void setVehicleId(Long vehicleId) {
		this.vehicleId = vehicleId;
	}

	public LocalDate getJoiningDate() {
		return joiningDate;
	}

	public void setJoiningDate(LocalDate joiningDate) {
		this.joiningDate = joiningDate;
	}

	public boolean isActive() {
		return isActive;
	}

	public void setActive(boolean isActive) {
		this.isActive = isActive;
	}

	public List<DriverAvailability> getDriverAvailabilities() {
		return driverAvailabilities;
	}

	public void setDriverAvailabilities(List<DriverAvailability> driverAvailabilities) {
		this.driverAvailabilities = driverAvailabilities;
	}

	public List<DriverUnavailability> getDriverUnavailabilities() {
		return driverUnavailabilities;
	}

	public void setDriverUnavailabilities(List<DriverUnavailability> driverUnavailabilities) {
		this.driverUnavailabilities = driverUnavailabilities;
	}
   
    
    
}