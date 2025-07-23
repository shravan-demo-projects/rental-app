package com.rental.repository;

import com.rental.entity.DeliverySlotConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalTime;
import java.util.Optional;


@Repository
public interface DeliverySlotConfigRepository extends JpaRepository<DeliverySlotConfig, Long> {

	Optional<DeliverySlotConfig> findByDeliveryServicesStartTimeAndDeliveryServicesEndTimeAndSlotInterval(
			LocalTime deliveryServicesStartTime, LocalTime deliveryServicesEndTime, Integer slotInterval);
}
