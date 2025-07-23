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
//
//@Repository
//public interface DriverRepository extends JpaRepository<Driver, Long>, JpaSpecificationExecutor<Driver> {
//
//    List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(String firstName, String lastName);
//
//    List<Driver> findByIsActive(boolean isActive);
//    @Query("select d from Driver d")
//    List<Driver> findAllShallow();
//
//    List<Driver> findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//            String phoneNumber,
//            String email,
//            String licenseNumber,
//            Long vehicleId
//    );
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
//    List<Driver> findAvailableDriversForPeriod(LocalDate fromDate, LocalDate toDate);
//
//    @Query("select d from Driver d")
//    List<Driver> findAllBasicDrivers();
//}


@Repository
public interface DriverRepository extends JpaRepository<Driver, Long>,
                                         JpaSpecificationExecutor<Driver> {

    List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
            String firstName, String lastName);

    List<Driver> findByIsActive(boolean isActive);

    // --- DO NOT FETCH BAGS HERE (avoids MultipleBagFetchException) ---
    @Query("select d from Driver d")
    List<Driver> findAllShallow();

    // For places where you really need both collections initialized manually
    @Query("select d from Driver d")
    List<Driver> findAllBasicDrivers();

    List<Driver> findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
            String phoneNumber,
            String email,
            String licenseNumber,
            Long vehicleId);

    Optional<Driver> findByPhoneNumber(String phoneNumber);
    Optional<Driver> findByEmail(String email);
    Optional<Driver> findByLicenseNumber(String licenseNumber);
    Optional<Driver> findByVehicleId(Long vehicleId);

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

