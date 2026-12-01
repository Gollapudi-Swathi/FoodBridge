
package com.foodbridge.distribution.model;

import java.sql.Timestamp;
import java.sql.Date;

public class Distribution {

    private int reportId;
    private int assignmentId;
    private int volunteerId;
    private int ngoId;

    private String foodName;

    private double assignedQuantity;
    private double collectedQuantity;
    private double distributedQuantity;
    private double remainingQuantity;

    private Timestamp collectionDate;
    private Timestamp distributionDate;

    private String distributionLocation;
    private String remarks;

    private String proofFileName;

    private String verificationStatus;
    private String ngoRemarks;

    private Timestamp submittedAt;

    public int getReportId() {
        return reportId;
    }

    public void setReportId(int reportId) {
        this.reportId = reportId;
    }

    public int getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(int assignmentId) {
        this.assignmentId = assignmentId;
    }

    public int getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(int volunteerId) {
        this.volunteerId = volunteerId;
    }

    public int getNgoId() {
        return ngoId;
    }

    public void setNgoId(int ngoId) {
        this.ngoId = ngoId;
    }

    public String getFoodName() {
        return foodName;
    }

    public void setFoodName(String foodName) {
        this.foodName = foodName;
    }

    public double getAssignedQuantity() {
        return assignedQuantity;
    }

    public void setAssignedQuantity(double assignedQuantity) {
        this.assignedQuantity = assignedQuantity;
    }

    public double getCollectedQuantity() {
        return collectedQuantity;
    }

    public void setCollectedQuantity(double collectedQuantity) {
        this.collectedQuantity = collectedQuantity;
    }

    public double getDistributedQuantity() {
        return distributedQuantity;
    }

    public void setDistributedQuantity(double distributedQuantity) {
        this.distributedQuantity = distributedQuantity;
    }

    public double getRemainingQuantity() {
        return remainingQuantity;
    }

    public void setRemainingQuantity(double remainingQuantity) {
        this.remainingQuantity = remainingQuantity;
    }

    public Timestamp getCollectionDate() {
        return collectionDate;
    }

    public void setCollectionDate(Timestamp collectionDate) {
        this.collectionDate = collectionDate;
    }

    public Timestamp getDistributionDate() {
        return distributionDate;
    }

    public void setDistributionDate(Timestamp distributionDate) {
        this.distributionDate = distributionDate;
    }

    public String getDistributionLocation() {
        return distributionLocation;
    }

    public void setDistributionLocation(String distributionLocation) {
        this.distributionLocation = distributionLocation;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getProofFileName() {
        return proofFileName;
    }

    public void setProofFileName(String proofFileName) {
        this.proofFileName = proofFileName;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public String getNgoRemarks() {
        return ngoRemarks;
    }

    public void setNgoRemarks(String ngoRemarks) {
        this.ngoRemarks = ngoRemarks;
    }

    public Timestamp getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Timestamp submittedAt) {
        this.submittedAt = submittedAt;
    }
}
