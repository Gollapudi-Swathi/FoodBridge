
package com.foodbridge.donation.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.foodbridge.donation.model.Donation;
import com.foodbridge.donation.model.FoodDetails;
import com.foodbridge.donation.model.PickupDetails;
import com.foodbridge.donation.util.DBConnection;
import com.foodbridge.donation.util.UserDBConnection;

public class DonationService {

    // Add a new food donation
    public boolean addDonation(Donation donation,
                               FoodDetails food,
                               PickupDetails pickup) {

        Connection con = null;

        PreparedStatement ps1 = null;
        PreparedStatement ps2 = null;
        PreparedStatement ps3 = null;

        ResultSet rs = null;

        try {

            con = DBConnection.getConnection();

            // Start transaction
            con.setAutoCommit(false);

            // Insert donation details
            String sql1 = "INSERT INTO donations "
                    + "(donor_id, food_name, food_type, description, quantity, unit, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

            ps1 = con.prepareStatement(sql1,
                    PreparedStatement.RETURN_GENERATED_KEYS);

            ps1.setInt(1, donation.getDonorId());
            ps1.setString(2, donation.getFoodName());
            ps1.setString(3, donation.getFoodType());
            ps1.setString(4, donation.getDescription());
            ps1.setDouble(5, donation.getQuantity());
            ps1.setString(6, donation.getUnit());
            ps1.setString(7, "PENDING");

            int result1 = ps1.executeUpdate();

            if (result1 == 0) {
                con.rollback();
                return false;
            }

            // Get generated donation ID
            rs = ps1.getGeneratedKeys();

            int donationId = 0;

            if (rs.next()) {
                donationId = rs.getInt(1);
            } else {
                con.rollback();
                return false;
            }

            rs.close();
            rs = null;

            ps1.close();
            ps1 = null;

            // Insert food details
            String sql2 = "INSERT INTO food_details "
                    + "(donation_id, prepared_at, safe_until, storage_type, packaging_status) "
                    + "VALUES (?, ?, ?, ?, ?)";

            ps2 = con.prepareStatement(sql2);

            ps2.setInt(1, donationId);
            ps2.setTimestamp(2, food.getPreparedAt());
            ps2.setTimestamp(3, food.getSafeUntil());
            ps2.setString(4, food.getStorageType());
            ps2.setString(5, food.getPackagingStatus());

            int result2 = ps2.executeUpdate();

            if (result2 == 0) {
                con.rollback();
                return false;
            }

            ps2.close();
            ps2 = null;

            // Insert pickup details
            String sql3 = "INSERT INTO pickup_details "
                    + "(donation_id, address, city, pincode, available_from, available_until, instructions) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

            ps3 = con.prepareStatement(sql3);

            ps3.setInt(1, donationId);
            ps3.setString(2, pickup.getAddress());
            ps3.setString(3, pickup.getCity());
            ps3.setString(4, pickup.getPincode());
            ps3.setTimestamp(5, pickup.getAvailableFrom());
            ps3.setTimestamp(6, pickup.getAvailableUntil());
            ps3.setString(7, pickup.getInstructions());

            int result3 = ps3.executeUpdate();

            if (result3 == 0) {
                con.rollback();
                return false;
            }

            // All three inserts successful
            con.commit();

            return true;

        } catch (Exception e) {

            try {
                if (con != null) {
                    con.rollback();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }

            e.printStackTrace();

            return false;

        } finally {

            try {

                if (rs != null) {
                    rs.close();
                }

                if (ps1 != null) {
                    ps1.close();
                }

                if (ps2 != null) {
                    ps2.close();
                }

                if (ps3 != null) {
                    ps3.close();
                }

                if (con != null) {
                    con.setAutoCommit(true);
                    con.close();
                }

            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }


    // Retrieve donations belonging to a particular donor
    public List<Donation> getDonations(int donorId) {

        List<Donation> donations = new ArrayList<>();

        String sql = "SELECT donation_id, donor_id, food_name, food_type, "
                + "description, quantity, unit, status, created_at "
                + "FROM donations WHERE donor_id = ? "
                + "ORDER BY donation_id DESC";

        try (
            Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)
        ) {

            ps.setInt(1, donorId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Donation donation = new Donation();

                    donation.setDonationId(rs.getInt("donation_id"));
                    donation.setDonorId(rs.getInt("donor_id"));
                    donation.setFoodName(rs.getString("food_name"));
                    donation.setFoodType(rs.getString("food_type"));
                    donation.setDescription(rs.getString("description"));
                    donation.setQuantity(rs.getDouble("quantity"));
                    donation.setUnit(rs.getString("unit"));
                    donation.setStatus(rs.getString("status"));
                    donation.setSubmittedDate(
                    	    rs.getString("created_at")
                    	);
                    donations.add(donation);
                }
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return donations;
    }
    public boolean updateDonation(
            int donationId,
            int donorId,
            Donation donation,
            FoodDetails food,
            PickupDetails pickup) {

        String donationSQL =
            "UPDATE donations SET food_name=?, food_type=?, description=?, quantity=?, unit=? " +
            "WHERE donation_id=? AND donor_id=? AND status='PENDING'";

        String foodSQL =
            "UPDATE food_details SET prepared_at=?, safe_until=?, storage_type=?, packaging_status=? " +
            "WHERE donation_id=?";

        String pickupSQL =
            "UPDATE pickup_details SET address=?, city=?, pincode=?, available_from=?, available_until=?, instructions=? " +
            "WHERE donation_id=?";

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                int updatedDonation;

                try (PreparedStatement ps = con.prepareStatement(donationSQL)) {

                    ps.setString(1, donation.getFoodName());
                    ps.setString(2, donation.getFoodType());
                    ps.setString(3, donation.getDescription());
                    ps.setDouble(4, donation.getQuantity());
                    ps.setString(5, donation.getUnit());
                    ps.setInt(6, donationId);
                    ps.setInt(7, donorId);

                    updatedDonation = ps.executeUpdate();
                }

                // No matching PENDING donation belonging to this donor
                if (updatedDonation != 1) {
                    con.rollback();
                    return false;
                }

                try (PreparedStatement ps = con.prepareStatement(foodSQL)) {

                    ps.setTimestamp(1, food.getPreparedAt());
                    ps.setTimestamp(2, food.getSafeUntil());
                    ps.setString(3, food.getStorageType());
                    ps.setString(4, food.getPackagingStatus());
                    ps.setInt(5, donationId);

                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        return false;
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(pickupSQL)) {

                    ps.setString(1, pickup.getAddress());
                    ps.setString(2, pickup.getCity());
                    ps.setString(3, pickup.getPincode());
                    ps.setTimestamp(4, pickup.getAvailableFrom());
                    ps.setTimestamp(5, pickup.getAvailableUntil());
                    ps.setString(6, pickup.getInstructions());
                    ps.setInt(7, donationId);

                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        return false;
                    }
                }

                con.commit();
                return true;

            } catch (Exception e) {
                con.rollback();
                throw e;

            } finally {
                con.setAutoCommit(true);
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


public List<Donation> getAcceptedDonations(List<Integer> donationIds) {

    List<Donation> donations = new ArrayList<>();

    if (donationIds == null || donationIds.isEmpty()) {
        return donations;
    }

    String placeholders = String.join(",",
            java.util.Collections.nCopies(donationIds.size(), "?"));

    String sql = "SELECT d.donation_id, d.donor_id, d.food_name, "
            + "d.food_type, d.description, d.quantity, d.unit, "
            + "d.status, d.created_at, f.safe_until "
            + "FROM donations d "
            + "JOIN food_details f ON d.donation_id = f.donation_id "
            + "WHERE d.donation_id IN (" + placeholders + ") "
            + "AND d.status IN ('ACCEPTED', 'ASSIGNED')";

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        for (int i = 0; i < donationIds.size(); i++) {
            ps.setInt(i + 1, donationIds.get(i));
        }

        ResultSet rs = ps.executeQuery();

        while (rs.next()) {

            Donation d = new Donation();

            d.setDonationId(rs.getInt("donation_id"));
            d.setDonorId(rs.getInt("donor_id"));
            d.setFoodName(rs.getString("food_name"));
            d.setFoodType(rs.getString("food_type"));
            d.setDescription(rs.getString("description"));
            d.setQuantity(rs.getDouble("quantity"));
            d.setUnit(rs.getString("unit"));
            d.setStatus(rs.getString("status"));
            d.setCreatedAt(rs.getTimestamp("created_at"));

            Timestamp safeTime = rs.getTimestamp("safe_until");

            if (safeTime != null) {
                d.setSafeUntil(safeTime.toString());
            }

            // Retrieve donor name from user_db
            String donorSql =
                    "SELECT COALESCE(NULLIF(d.organization_name, ''), "
                    + "u.full_name) AS donor_name "
                    + "FROM donors d "
                    + "JOIN users u ON d.user_id = u.user_id "
                    + "WHERE d.donor_id = ?";

            try (Connection userCon = UserDBConnection.getConnection();
                 PreparedStatement donorPs =
                         userCon.prepareStatement(donorSql)) {

                donorPs.setInt(1, d.getDonorId());

                try (ResultSet donorRs = donorPs.executeQuery()) {

                    if (donorRs.next()) {
                        d.setDonorName(donorRs.getString("donor_name"));
                    } else {
                        d.setDonorName("Unknown Donor");
                    }
                }
            }

            donations.add(d);
        }

    } catch (Exception e) {
        e.printStackTrace();
    }

    return donations;
}

}
