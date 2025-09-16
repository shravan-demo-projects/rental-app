package com.rental.entity;

import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "delivery_time_slot")
public class DeliveryTimeSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "slot_label", nullable = false)
    private String slotLabel;

    public DeliveryTimeSlot() {
    }

    public DeliveryTimeSlot(LocalTime startTime, LocalTime endTime, String slotLabel) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.slotLabel = slotLabel;
    }

    public DeliveryTimeSlot(Long id, LocalTime startTime, LocalTime endTime, String slotLabel) {
		super();
		this.id = id;
		this.startTime = startTime;
		this.endTime = endTime;
		this.slotLabel = slotLabel;
	}

	public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getSlotLabel() {
        return slotLabel;
    }

    public void setSlotLabel(String slotLabel) {
        this.slotLabel = slotLabel;
    }

    @Override
    public String toString() {
        return "DeliveryTimeSlot{" +
               "id=" + id +
               ", startTime=" + startTime +
               ", endTime=" + endTime +
               ", slotLabel='" + slotLabel + '\'' +
               '}';
    }
}