// In com.rental.dto (or a suitable DTO package)
package com.rental.dto;

import java.io.Serializable;
import java.util.Objects;

public class SimpleSlotLabelDTO implements Serializable {
    private static final long serialVersionUID = 1L; 

    private String slotLabel;

    // Constructors
    public SimpleSlotLabelDTO() {
    }

    public SimpleSlotLabelDTO(String slotLabel) {
        this.slotLabel = slotLabel;
    }

    // Getter and Setter
    public String getSlotLabel() {
        return slotLabel;
    }

    public void setSlotLabel(String slotLabel) {
        this.slotLabel = slotLabel;
    }

    // equals and hashCode for proper Set behavior if used, or for comparison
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