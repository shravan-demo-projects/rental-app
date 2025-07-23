package com.rental.dto;

import java.time.LocalTime;
import java.util.Objects;

public class DeliveryTimeSlotDTO {

    private String slotLabel;     
    private LocalTime startTime; 
    private LocalTime endTime;
    private String status; 
    private boolean isAvailable;

    public DeliveryTimeSlotDTO() {
    }
    public DeliveryTimeSlotDTO(String slotLabel, String status, boolean isAvailable) {
        this.slotLabel = slotLabel;
        this.status = status;
        this.isAvailable = isAvailable;
    }
    public DeliveryTimeSlotDTO(String slotLabel, LocalTime startTime, LocalTime endTime, String status, boolean isAvailable) {
        this.slotLabel = slotLabel;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.isAvailable = isAvailable;
    }
    
    
    public DeliveryTimeSlotDTO(String slotLabel, LocalTime startTime, LocalTime endTime) {
		super();
		this.slotLabel = slotLabel;
		this.startTime = startTime;
		this.endTime = endTime;
	}
	public String getSlotLabel() {
        return slotLabel;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getStatus() {
        return status;
    }

    public boolean getIsAvailable() {
        return isAvailable;
    }
    public void setSlotLabel(String slotLabel) {
        this.slotLabel = slotLabel;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setIsAvailable(boolean available) {
        isAvailable = available;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DeliveryTimeSlotDTO that = (DeliveryTimeSlotDTO) o;
        return isAvailable == that.isAvailable &&
               Objects.equals(slotLabel, that.slotLabel) &&
               Objects.equals(startTime, that.startTime) &&
               Objects.equals(endTime, that.endTime) &&
               Objects.equals(status, that.status);
    }

    @Override
    public int hashCode() {
        return Objects.hash(slotLabel, startTime, endTime, status, isAvailable);
    }

    @Override
    public String toString() {
        return "DeliveryTimeSlotDTO{" +
               "slotLabel='" + slotLabel + '\'' +
               ", startTime=" + startTime +
               ", endTime=" + endTime +
               ", status='" + status + '\'' +
               ", isAvailable=" + isAvailable +
               '}';
    }
}