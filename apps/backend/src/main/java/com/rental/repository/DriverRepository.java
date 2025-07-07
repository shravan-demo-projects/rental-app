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
//    List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(String name, String name2);
//
//    List<Driver> findByIsActive(boolean isActive);
//
//    Optional<Driver> findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(String phoneNumber, String email, String licenseNumber, Long vehicleId);
//
//    Optional<Driver> findByPhoneNumber(String phoneNumber);
//    Optional<Driver> findByEmail(String email);
//    Optional<Driver> findByLicenseNumber(String licenseNumber);
//    Optional<Driver> findByVehicleId(Long vehicleId);
//
//    /**
//     * Finds active drivers who have a DriverAvailability record that covers the entire rental period
//     * AND do not have any overlapping DriverUnavailability records.
//     * This query is more robust as it considers both availability and unavailability.
//     *
//     * @param fromDate The start date of the rental period.
//     * @param toDate The end date of the rental period.
//     * @return A list of drivers available for the specified period.
//     */
//    @Query("SELECT d FROM Driver d WHERE d.isActive = true " +
//           "AND EXISTS (" +
//           "    SELECT da FROM DriverAvailability da WHERE da.driver = d " +
//           "    AND da.availableFrom <= :fromDate AND da.availableTo >= :toDate" +
//           ") " +
//           "AND NOT EXISTS (" +
//           "    SELECT du FROM DriverUnavailability du WHERE du.driver = d " +
//           "    AND du.unavailableFrom <= :toDate AND du.unavailableTo >= :fromDate" +
//           ")")
//    List<Driver> findAvailableDriversForPeriod(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
//}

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

    /* ─────────── Simple look‑ups ─────────── */

    List<Driver> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
            String firstName, String lastName);

    List<Driver> findByIsActive(boolean isActive);

    /* Changed: may return multiple rows, so use List<Driver> */
    List<Driver> findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
            String phoneNumber,
            String email,
            String licenseNumber,
            Long vehicleId);

    /* One‑field unique lookups (still Optional) */
    Optional<Driver> findByPhoneNumber(String phoneNumber);
    Optional<Driver> findByEmail(String email);
    Optional<Driver> findByLicenseNumber(String licenseNumber);
    Optional<Driver> findByVehicleId(Long vehicleId);

    /* ─────────── Custom period‑based availability query ─────────── */

    /**
     * Finds active drivers whose availability spans the entire rental period
     * and who have NO overlapping unavailability for that same period.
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
