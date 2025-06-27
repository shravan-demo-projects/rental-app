package com.rental;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class RentalapplicationApplication {

	public static void main(String[] args) {
		SpringApplication.run(RentalapplicationApplication.class, args);
	}

}
