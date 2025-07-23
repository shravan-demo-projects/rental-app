package com.rental.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalTime;

public class DeliverySlotConfigDto {
	
	private Long deliverySlotId;

    @NotNull(message = "Start time is required")
    private LocalTime deliveryServicesStartTime;

    @NotNull(message = "End time is required")
    private LocalTime deliveryServicesEndTime;

    @NotNull(message = "Slot interval is required")
    @Positive(message = "Slot interval must be positive")
    @Min(value = 1, message = "Slot interval must be at least 1 minute")
    @Max(value = 1440, message = "Slot interval cannot exceed 1440 minutes")
    private Integer slotInterval;

	public Long getDeliverySlotId() {
		return deliverySlotId;
	}

	public void setDeliverySlotId(Long deliverySlotId) {
		this.deliverySlotId = deliverySlotId;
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
