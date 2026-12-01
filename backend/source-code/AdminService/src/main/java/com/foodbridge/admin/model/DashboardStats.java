package com.foodbridge.admin.model;

public class DashboardStats {

    private int totalUsers;
    private int totalDonations;
    private int totalNGOs;
    private int totalVolunteers;
    private int totalAssignments;
    private int totalDistributions;

    public DashboardStats() {
    }

    public int getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(int totalUsers) {
        this.totalUsers = totalUsers;
    }

    public int getTotalDonations() {
        return totalDonations;
    }

    public void setTotalDonations(int totalDonations) {
        this.totalDonations = totalDonations;
    }

    public int getTotalNGOs() {
        return totalNGOs;
    }

    public void setTotalNGOs(int totalNGOs) {
        this.totalNGOs = totalNGOs;
    }

    public int getTotalVolunteers() {
        return totalVolunteers;
    }

    public void setTotalVolunteers(int totalVolunteers) {
        this.totalVolunteers = totalVolunteers;
    }

    public int getTotalAssignments() {
        return totalAssignments;
    }

    public void setTotalAssignments(int totalAssignments) {
        this.totalAssignments = totalAssignments;
    }

    public int getTotalDistributions() {
        return totalDistributions;
    }

    public void setTotalDistributions(int totalDistributions) {
        this.totalDistributions = totalDistributions;
    }
}