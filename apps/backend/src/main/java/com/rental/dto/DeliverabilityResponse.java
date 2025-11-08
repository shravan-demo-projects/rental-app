package com.rental.dto;

public class DeliverabilityResponse {
    private boolean deliverable;
    private Long storeId;
    private String storeName;
    private Double storeLatitude;  
    private Double storeLongitude; 
    private Double distanceMiles;
    private Integer radiusMiles;

    public DeliverabilityResponse() {}

    public DeliverabilityResponse(boolean deliverable) {
        this.deliverable = deliverable;
    }

    public static DeliverabilityResponse notDeliverable() {
        return new DeliverabilityResponse(false);
    }

    public boolean isDeliverable() { return deliverable; }
    public void setDeliverable(boolean deliverable) { this.deliverable = deliverable; }
    public Long getStoreId() { return storeId; }
    public void setStoreId(Long storeId) { this.storeId = storeId; }
    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public Double getStoreLatitude() { return storeLatitude; }
    public void setStoreLatitude(Double storeLatitude) { this.storeLatitude = storeLatitude; }
    public Double getStoreLongitude() { return storeLongitude; }
    public void setStoreLongitude(Double storeLongitude) { this.storeLongitude = storeLongitude; }
    public Double getDistanceMiles() { return distanceMiles; }
    public void setDistanceMiles(Double distanceMiles) { this.distanceMiles = distanceMiles; }
    public Integer getRadiusMiles() { return radiusMiles; }
    public void setRadiusMiles(Integer radiusMiles) { this.radiusMiles = radiusMiles; }
}
