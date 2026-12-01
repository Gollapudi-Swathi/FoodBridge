
package com.foodbridge.donation.model;

import java.sql.Timestamp;

public class FoodDetails {

    private int detailId;
    private int donationId;
    private Timestamp preparedAt;
    private Timestamp safeUntil;
    private String storageType;
    private String packagingStatus;

    public FoodDetails() {

    }

    public int getDetailId() {
        return detailId;
    }

    public void setDetailId(int detailId) {
        this.detailId = detailId;
    }

    public int getDonationId() {
        return donationId;
    }

    public void setDonationId(int donationId) {
        this.donationId = donationId;
    }

    public Timestamp getPreparedAt() {
        return preparedAt;
    }

    public void setPreparedAt(Timestamp preparedAt) {
        this.preparedAt = preparedAt;
    }

    public Timestamp getSafeUntil() {
        return safeUntil;
    }

    public void setSafeUntil(Timestamp safeUntil) {
        this.safeUntil = safeUntil;
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType;
    }

    public String getPackagingStatus() {
        return packagingStatus;
    }

    public void setPackagingStatus(String packagingStatus) {
        this.packagingStatus = packagingStatus;
    }
}

