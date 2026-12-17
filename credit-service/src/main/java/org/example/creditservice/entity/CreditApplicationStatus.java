package org.example.creditservice.entity;

public enum CreditApplicationStatus {
    PENDING("En attente"),
    ACCEPTED("Acceptée"),
    REFUSED("Refusée");

    private final String label;

    CreditApplicationStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
