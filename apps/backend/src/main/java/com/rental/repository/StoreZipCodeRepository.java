package com.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.rental.entity.StoreZipCode;

@Repository
public interface StoreZipCodeRepository extends JpaRepository<StoreZipCode, Long> {

	

}
