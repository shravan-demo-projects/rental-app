package com.rental.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rental.entity.AboutUs;
import com.rental.entity.ContactUs;

@Repository
public interface AboutUsRepository extends JpaRepository<AboutUs, Long> {

	boolean existsBy();

	Optional<AboutUs> findTopByOrderByIdDesc();

}
