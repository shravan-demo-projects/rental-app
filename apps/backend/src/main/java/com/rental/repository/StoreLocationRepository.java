package com.rental.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rental.entity.DeliveryDistanceRate;
import com.rental.entity.StoreLocation;

@Repository
public interface StoreLocationRepository extends JpaRepository<StoreLocation, Long>{

	Optional<StoreLocation> findByNameAndAddress(String name, String address);

	Optional<StoreLocation> findByLatitudeAndLongitude(Double latitude, Double longitude);

	Optional<List<StoreLocation>> findByDeliveryZipCodes_ZipCode(String zip);

}
