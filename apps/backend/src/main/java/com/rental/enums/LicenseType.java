package com.rental.enums;

public enum LicenseType {
    COMMERCIAL,
    PERSONAL,
    MOTORCYCLE,
    HEAVY_VEHICLE,
    LIGHT_VEHICLE,
    INTERNATIONAL;

    @Override
    public String toString() {
        String name = name().toLowerCase().replace('_', ' ');
        return name.substring(0, 1).toUpperCase() + name.substring(1);
    }
}
