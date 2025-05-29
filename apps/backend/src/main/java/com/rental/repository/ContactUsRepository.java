package com.rental.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rental.entity.ContactUs;

@Repository
public interface ContactUsRepository extends JpaRepository<ContactUs,Long>{

	boolean existsBy();

	Optional<ContactUs> findTopByOrderByIdDesc();

}
