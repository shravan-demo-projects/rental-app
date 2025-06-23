package com.rental.repository;

import com.rental.entity.Driver;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
//
//@Repository
//public interface DriverRepository extends JpaRepository<Driver, Long> {
//
//	List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(String name, String name2);
//}

@Repository
public interface DriverRepository extends JpaRepository<Driver, Long>, JpaSpecificationExecutor<Driver> {
	List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(String name, String name2);
   
}
