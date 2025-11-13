package com.rental.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.rental.entity.StoreLocation;

@Repository
public interface StoreLocationRepository extends JpaRepository<StoreLocation, Long>, JpaSpecificationExecutor<StoreLocation> {

	Optional<StoreLocation> findByNameAndAddress(String name, String address);

	Optional<StoreLocation> findByLatitudeAndLongitude(Double latitude, Double longitude);

	Optional<List<StoreLocation>> findByDeliveryZipCodes_ZipCode(String zip);

	Optional<List<StoreLocation>> findByNameContainingIgnoreCase(String name);

	Optional<List<StoreLocation>> findByAddressContainingIgnoreCase(String address);
	
	Optional<List<StoreLocation>> findByDeliveryZipCodes_CityContainingIgnoreCase(String city);

	Optional<List<StoreLocation>> findByDeliveryZipCodes_StateContainingIgnoreCase(String state);

	Optional<List<StoreLocation>> findByRadius(int radius);
}
