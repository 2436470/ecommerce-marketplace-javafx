package com.marketplace.products.model;

public enum AvailabilityStatus {
    IN_STOCK("In Stock"),
    OUT_OF_STOCK("Out of Stock"),
    INACTIVE("Inactive"),
    UNAVAILABLE("Unavailable");

    private final String label;

    AvailabilityStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
