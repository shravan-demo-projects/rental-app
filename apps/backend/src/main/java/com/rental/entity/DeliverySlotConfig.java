package com.rental.entity;
import jakarta.persistence.*;

import java.time.LocalTime;

@Entity
@Table(name = "delivery_slot_config")
public class DeliverySlotConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "delivery_services_start_time", nullable = false)
    private LocalTime deliveryServicesStartTime;

    @Column(name = "delivery_services_end_time", nullable = false)
    private LocalTime deliveryServicesEndTime;

    @Column(name = "slot_interval", nullable = false)
    private Integer slotInterval;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public LocalTime getDeliveryServicesStartTime() {
		return deliveryServicesStartTime;
	}

	public void setDeliveryServicesStartTime(LocalTime deliveryServicesStartTime) {
		this.deliveryServicesStartTime = deliveryServicesStartTime;
	}

	public LocalTime getDeliveryServicesEndTime() {
		return deliveryServicesEndTime;
	}

	public void setDeliveryServicesEndTime(LocalTime deliveryServicesEndTime) {
		this.deliveryServicesEndTime = deliveryServicesEndTime;
	}

	public Integer getSlotInterval() {
		return slotInterval;
	}

	public void setSlotInterval(Integer slotInterval) {
		this.slotInterval = slotInterval;
	}
    
}
