package com.rental.dto;

import java.io.Serializable;
import java.util.Objects;

public class SimpleSlotLabelDTO implements Serializable {
	
    private static final long serialVersionUID = 1L; 

    private String slotLabel;
    
    public SimpleSlotLabelDTO() {
    }

    public SimpleSlotLabelDTO(String slotLabel) {
        this.slotLabel = slotLabel;
    }
    
    public String getSlotLabel() {
        return slotLabel;
    }

    public void setSlotLabel(String slotLabel) {
        this.slotLabel = slotLabel;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SimpleSlotLabelDTO that = (SimpleSlotLabelDTO) o;
        return Objects.equals(slotLabel, that.slotLabel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(slotLabel);
    }

    @Override
    public String toString() {
        return "SimpleSlotLabelDTO{" +
               "slotLabel='" + slotLabel + '\'' +
               '}';
    }
}