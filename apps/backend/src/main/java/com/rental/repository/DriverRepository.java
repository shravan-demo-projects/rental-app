//package com.rental.repository;
//
//import com.rental.entity.Driver;
//
//import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
//import org.springframework.data.jpa.repository.Query;
//import org.springframework.data.repository.query.Param;
//import org.springframework.stereotype.Repository;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Optional;
//
//@Repository
//public interface DriverRepository extends JpaRepository<Driver, Long>,
//                                         JpaSpecificationExecutor<Driver> {
//
//    List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
//            String firstName, String lastName);
//
//    List<Driver> findByIsActive(boolean isActive);
//
//    // --- DO NOT FETCH BAGS HERE (avoids MultipleBagFetchException) ---
//    @Query("select d from Driver d")
//    List<Driver> findAllShallow();
//
//    // For places where you really need both collections initialized manually
//    @Query("select d from Driver d")
//    List<Driver> findAllBasicDrivers();
//
//    List<Driver> findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//            String phoneNumber,
//            String email,
//            String licenseNumber,
//            Long vehicleId);
//
//    Optional<Driver> findByPhoneNumber(String phoneNumber);
//    Optional<Driver> findByEmail(String email);
//    Optional<Driver> findByLicenseNumber(String licenseNumber);
//    Optional<Driver> findByVehicleId(Long vehicleId);
//
//    @Query("""
//           SELECT d FROM Driver d
//           WHERE d.isActive = true
//             AND EXISTS (
//                 SELECT da FROM DriverAvailability da
//                 WHERE da.driver = d
//                   AND da.availableFrom <= :fromDate
//                   AND da.availableTo   >= :toDate
//             )
//             AND NOT EXISTS (
//                 SELECT du FROM DriverUnavailability du
//                 WHERE du.driver = d
//                   AND du.unavailableFrom <= :toDate
//                   AND du.unavailableTo   >= :fromDate
//             )
//           """)
//    List<Driver> findAvailableDriversForPeriod(@Param("fromDate") LocalDate fromDate,
//                                               @Param("toDate")   LocalDate toDate);
//}
//


//=========

//
//package com.rental.repository;
//
//import com.rental.entity.Driver;
//import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
//import org.springframework.data.jpa.repository.Query;
//import org.springframework.data.repository.query.Param;
//import org.springframework.stereotype.Repository;
//
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Optional;
//
//@Repository
//public interface DriverRepository extends JpaRepository<Driver, Long>, JpaSpecificationExecutor<Driver> {
//
//    List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(String firstName, String lastName);
//
//    List<Driver> findByIsActive(boolean isActive);
//
//    // Shallow fetch (no bags) – keep if you still need it somewhere
//    @Query("select d from Driver d")
//    List<Driver> findAllShallow();
//
//    // >>> NEW: fetch both collections in one go to avoid LazyInitializationException on server
//    @Query("select distinct d from Driver d " +
//           "left join fetch d.driverAvailabilities av " +
//           "left join fetch d.driverUnavailabilities un")
//    List<Driver> findAllWithCalendars();
//
//    List<Driver> findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(String phoneNumber, String email, String licenseNumber, Long vehicleId);
//
//    Optional<Driver> findByPhoneNumber(String phoneNumber);
//    Optional<Driver> findByEmail(String email);
//    Optional<Driver> findByLicenseNumber(String licenseNumber);
//    Optional<Driver> findByVehicleId(Long vehicleId);
//
//    @Query("""
//           SELECT d FROM Driver d
//           WHERE d.isActive = true
//             AND EXISTS (
//                 SELECT da FROM DriverAvailability da
//                 WHERE da.driver = d
//                   AND da.availableFrom <= :fromDate
//                   AND da.availableTo   >= :toDate
//             )
//             AND NOT EXISTS (
//                 SELECT du FROM DriverUnavailability du
//                 WHERE du.driver = d
//                   AND du.unavailableFrom <= :toDate
//                   AND du.unavailableTo   >= :fromDate
//             )
//           """)
//    List<Driver> findAvailableDriversForPeriod(@Param("fromDate") LocalDate fromDate,
//                                               @Param("toDate")   LocalDate toDate);
//}
//


package com.rental.repository;

import com.rental.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Long>,
                                         JpaSpecificationExecutor<Driver> {

    /* ------------ Simple finders ------------ */

    List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(String firstName, String lastName);

    List<Driver> findByIsActive(boolean isActive);

    Optional<Driver> findByPhoneNumber(String phoneNumber);
    Optional<Driver> findByEmail(String email);
    Optional<Driver> findByLicenseNumber(String licenseNumber);
    Optional<Driver> findByVehicleId(String vehicleId);

    /**
     * Used to check duplicates when creating/updating a driver.
     */
    List<Driver> findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(String phoneNumber,
                                                                     String email,
                                                                     String licenseNumber,
                                                                     String vehicleId);

    /* ------------ Lightweight loads to avoid MultipleBagFetchException ------------ */

    /**
     * Plain list without forcing fetch of collections (use Hibernate.initialize(...) later).
     */
    @Query("select d from Driver d")
    List<Driver> findAllShallow();

    /**
     * Same as shallow – kept separate just for readability in service layer.
     */
    @Query("select d from Driver d")
    List<Driver> findAllBasicDrivers();

    /* ------------ Availability window search ------------ */

    /**
     * Find drivers who are ACTIVE, available for the whole period [fromDate,toDate],
     * and NOT unavailable in that period.
     */
    @Query("""
           SELECT d FROM Driver d
           WHERE d.isActive = true
             AND EXISTS (
                 SELECT da FROM DriverAvailability da
                 WHERE da.driver = d
                   AND da.availableFrom <= :fromDate
                   AND da.availableTo   >= :toDate
             )
             AND NOT EXISTS (
                 SELECT du FROM DriverUnavailability du
                 WHERE du.driver = d
                   AND du.unavailableFrom <= :toDate
                   AND du.unavailableTo   >= :fromDate
             )
           """)
    List<Driver> findAvailableDriversForPeriod(@Param("fromDate") LocalDate fromDate,
                                               @Param("toDate")   LocalDate toDate);
}
