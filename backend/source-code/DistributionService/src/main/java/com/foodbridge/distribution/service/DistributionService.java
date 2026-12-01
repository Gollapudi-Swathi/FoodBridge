
package com.foodbridge.distribution.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.foodbridge.distribution.model.Distribution;
import com.foodbridge.distribution.util.DBConnection;

public class DistributionService {

    // Submit a volunteer distribution report
    public int submitReport(Distribution report) throws Exception {

        String sql = "INSERT INTO distribution_reports "
                + "(assignment_id, volunteer_id, ngo_id, food_name, "
                + "assigned_quantity, collected_quantity, distributed_quantity, "
                + "remaining_quantity, collection_date, distribution_date, "
                + "distribution_location, remarks, proof_file_name) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, report.getAssignmentId());
            ps.setInt(2, report.getVolunteerId());
            ps.setInt(3, report.getNgoId());
            ps.setString(4, report.getFoodName());

            ps.setDouble(5, report.getAssignedQuantity());
            ps.setDouble(6, report.getCollectedQuantity());
            ps.setDouble(7, report.getDistributedQuantity());
            ps.setDouble(8, report.getRemainingQuantity());

            ps.setTimestamp(9, report.getCollectionDate());
            ps.setTimestamp(10, report.getDistributionDate());

            ps.setString(11, report.getDistributionLocation());
            ps.setString(12, report.getRemarks());
            ps.setString(13, report.getProofFileName());

            int rows = ps.executeUpdate();

            if (rows > 0) {

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        }

        return 0;
    }


    // Get distribution reports belonging to an NGO
    public List<Distribution> getReportsByNGO(int ngoId)
            throws Exception {

        List<Distribution> reports = new ArrayList<>();

        String sql = "SELECT * FROM distribution_reports "
                + "WHERE ngo_id = ? ORDER BY submitted_at DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, ngoId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Distribution report = mapReport(rs);
                    reports.add(report);
                }
            }
        }

        return reports;
    }


    // Verify or reject a distribution report
    public boolean updateVerificationStatus(
            int reportId,
            int ngoId,
            String status,
            String ngoRemarks) throws Exception {

        String sql = "UPDATE distribution_reports "
                + "SET verification_status = ?, ngo_remarks = ? "
                + "WHERE report_id = ? AND ngo_id = ? "
                + "AND verification_status = 'PENDING'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setString(2, ngoRemarks);
            ps.setInt(3, reportId);
            ps.setInt(4, ngoId);

            return ps.executeUpdate() > 0;
        }
    }

 // Get a distribution report using report ID and NGO ID
 public Distribution getReportById(int reportId, int ngoId) throws Exception {

     String sql = "SELECT * FROM distribution_reports "
                + "WHERE report_id = ? AND ngo_id = ?";

     try (Connection con = DBConnection.getConnection();
          PreparedStatement ps = con.prepareStatement(sql)) {

         ps.setInt(1, reportId);
         ps.setInt(2, ngoId);

         try (ResultSet rs = ps.executeQuery()) {

             if (rs.next()) {
                 return mapReport(rs);
             }
         }
     }

     return null;
 }


    // Convert database row into Distribution object
    private Distribution mapReport(ResultSet rs) throws Exception {

        Distribution report = new Distribution();

        report.setReportId(rs.getInt("report_id"));
        report.setAssignmentId(rs.getInt("assignment_id"));
        report.setVolunteerId(rs.getInt("volunteer_id"));
        report.setNgoId(rs.getInt("ngo_id"));

        report.setFoodName(rs.getString("food_name"));

        report.setAssignedQuantity(rs.getDouble("assigned_quantity"));
        report.setCollectedQuantity(rs.getDouble("collected_quantity"));
        report.setDistributedQuantity(rs.getDouble("distributed_quantity"));
        report.setRemainingQuantity(rs.getDouble("remaining_quantity"));

        report.setCollectionDate(rs.getTimestamp("collection_date"));
        report.setDistributionDate(rs.getTimestamp("distribution_date"));

        report.setDistributionLocation(
                rs.getString("distribution_location"));

        report.setRemarks(rs.getString("remarks"));
        report.setProofFileName(rs.getString("proof_file_name"));

        report.setVerificationStatus(
                rs.getString("verification_status"));

        report.setNgoRemarks(rs.getString("ngo_remarks"));
        report.setSubmittedAt(rs.getTimestamp("submitted_at"));

        return report;
    }
}
