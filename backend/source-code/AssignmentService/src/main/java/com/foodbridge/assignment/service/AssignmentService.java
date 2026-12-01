package com.foodbridge.assignment.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import com.foodbridge.assignment.model.Assignment;
import com.foodbridge.assignment.util.DBConnection;

public class AssignmentService {

    // Assign a volunteer to a donation
    public boolean assignVolunteer(Assignment assignment) {

        String checkQuery =
                "SELECT assignment_id FROM assignments WHERE donation_id = ?";

        String insertQuery =
                "INSERT INTO assignments " +
                "(donation_id, ngo_id, volunteer_id, pickup_address, " +
                "pickup_date, pickup_time, instructions, pickup_status, " +
                "distribution_status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection()) {

            try (PreparedStatement check = con.prepareStatement(checkQuery)) {

                check.setInt(1, assignment.getDonationId());

                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        return false;
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement(insertQuery)) {

                ps.setInt(1, assignment.getDonationId());
                ps.setInt(2, assignment.getNgoId());
                ps.setInt(3, assignment.getVolunteerId());
                ps.setString(4, assignment.getPickupAddress());
                ps.setDate(5, assignment.getPickupDate());
                ps.setTime(6, assignment.getPickupTime());
                ps.setString(7, assignment.getInstructions());
                ps.setString(8, "ASSIGNED");
                ps.setString(9, "PENDING");

                return ps.executeUpdate() > 0;
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


    // Get assignment details using donation ID
    public Assignment getAssignmentByDonationId(int donationId) {

        String query =
                "SELECT * FROM assignments WHERE donation_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, donationId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapAssignment(rs);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }


    // Get all assignments belonging to a volunteer
    public List<Assignment> getAssignmentsByVolunteerId(int volunteerId) {

        List<Assignment> assignments = new ArrayList<>();

        String query =
                "SELECT * FROM assignments " +
                "WHERE volunteer_id = ? " +
                "ORDER BY pickup_date ASC, pickup_time ASC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, volunteerId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    assignments.add(mapAssignment(rs));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return assignments;
    }


    // Volunteer updates pickup status
    public boolean updatePickupStatus(int assignmentId, int volunteerId) {

        String query =
                "UPDATE assignments SET pickup_status = 'PICKED_UP' " +
                "WHERE assignment_id = ? " +
                "AND volunteer_id = ? " +
                "AND pickup_status = 'ASSIGNED'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, assignmentId);
            ps.setInt(2, volunteerId);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


    // Volunteer updates distribution status
    public boolean updateDistributionStatus(int assignmentId, int volunteerId) {

        String query =
                "UPDATE assignments SET distribution_status = 'DISTRIBUTED' " +
                "WHERE assignment_id = ? " +
                "AND volunteer_id = ? " +
                "AND pickup_status = 'PICKED_UP' " +
                "AND distribution_status = 'PENDING'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, assignmentId);
            ps.setInt(2, volunteerId);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


    // Get volunteer dashboard statistics
    public Map<String, Integer> getVolunteerStatistics(int volunteerId) {

        Map<String, Integer> stats = new HashMap<>();

        String query =
                "SELECT COUNT(*) AS total, " +
                "SUM(CASE WHEN pickup_status = 'ASSIGNED' THEN 1 ELSE 0 END) AS pending, " +
                "SUM(CASE WHEN pickup_status = 'PICKED_UP' THEN 1 ELSE 0 END) AS pickedUp, " +
                "SUM(CASE WHEN distribution_status = 'DISTRIBUTED' THEN 1 ELSE 0 END) AS distributed, " +
                "SUM(CASE WHEN distribution_status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed " +
                "FROM assignments WHERE volunteer_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, volunteerId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    stats.put("total", rs.getInt("total"));
                    stats.put("pending", rs.getInt("pending"));
                    stats.put("pickedUp", rs.getInt("pickedUp"));
                    stats.put("distributed", rs.getInt("distributed"));
                    stats.put("completed", rs.getInt("completed"));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return stats;
    }


    // Convert database record into Assignment object
    private Assignment mapAssignment(ResultSet rs) throws Exception {

        Assignment assignment = new Assignment();

        assignment.setAssignmentId(rs.getInt("assignment_id"));
        assignment.setDonationId(rs.getInt("donation_id"));
        assignment.setNgoId(rs.getInt("ngo_id"));
        assignment.setVolunteerId(rs.getInt("volunteer_id"));
        assignment.setAssignedAt(rs.getTimestamp("assigned_at"));
        assignment.setPickupStatus(rs.getString("pickup_status"));
        assignment.setDistributionStatus(rs.getString("distribution_status"));
        assignment.setPickupAddress(rs.getString("pickup_address"));
        assignment.setPickupDate(rs.getDate("pickup_date"));
        assignment.setPickupTime(rs.getTime("pickup_time"));
        assignment.setInstructions(rs.getString("instructions"));

        return assignment;
    }
 // Get assignment details using assignment ID
    public Assignment getAssignmentById(int assignmentId) {

        String query =
                "SELECT * FROM assignments WHERE assignment_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, assignmentId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapAssignment(rs);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

}