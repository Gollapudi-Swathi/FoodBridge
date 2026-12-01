
package com.foodbridge.ngo.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.foodbridge.ngo.model.NGO;
import com.foodbridge.ngo.model.DonationDecision;
import com.foodbridge.ngo.util.DBConnection;

public class NGOService {

    // 1. Register NGO profile
    public boolean registerNGO(NGO ngo) {

        String sql = "INSERT INTO ngos "
                + "(user_id, organization_name, registration_number, "
                + "contact_person, phone, address, city, state, pincode) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, ngo.getUserId());
            ps.setString(2, ngo.getOrganizationName());
            ps.setString(3, ngo.getRegistrationNumber());
            ps.setString(4, ngo.getContactPerson());
            ps.setString(5, ngo.getPhone());
            ps.setString(6, ngo.getAddress());
            ps.setString(7, ngo.getCity());
            ps.setString(8, ngo.getState());
            ps.setString(9, ngo.getPincode());

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }


    // 2. Get NGO profile using user ID
    public NGO getNGOByUserId(int userId) {

        NGO ngo = null;

        String sql = "SELECT * FROM ngos WHERE user_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, userId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {

                ngo = new NGO();

                ngo.setNgoId(rs.getInt("ngo_id"));
                ngo.setUserId(rs.getInt("user_id"));
                ngo.setOrganizationName(
                        rs.getString("organization_name"));
                ngo.setRegistrationNumber(
                        rs.getString("registration_number"));
                ngo.setContactPerson(
                        rs.getString("contact_person"));
                ngo.setPhone(rs.getString("phone"));
                ngo.setAddress(rs.getString("address"));
                ngo.setCity(rs.getString("city"));
                ngo.setState(rs.getString("state"));
                ngo.setPincode(rs.getString("pincode"));
                ngo.setVerificationStatus(
                        rs.getString("verification_status"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return ngo;
    }


    // 3. Save NGO donation decision
    public boolean saveDonationDecision(DonationDecision decision) {

        String sql = "INSERT INTO donation_decisions "
                + "(donation_id, ngo_id, decision, remarks) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, decision.getDonationId());
            ps.setInt(2, decision.getNgoId());
            ps.setString(3, decision.getDecision());
            ps.setString(4, decision.getRemarks());

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }
    public boolean updateNGO(NGO ngo) {

        String sql = "UPDATE ngos SET organization_name=?, "
                   + "registration_number=?, contact_person=?, "
                   + "phone=?, address=?, city=?, state=?, pincode=? "
                   + "WHERE user_id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, ngo.getOrganizationName());
            ps.setString(2, ngo.getRegistrationNumber());
            ps.setString(3, ngo.getContactPerson());
            ps.setString(4, ngo.getPhone());
            ps.setString(5, ngo.getAddress());
            ps.setString(6, ngo.getCity());
            ps.setString(7, ngo.getState());
            ps.setString(8, ngo.getPincode());
            ps.setInt(9, ngo.getUserId());

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    public List<Integer> getAcceptedDonationIds(int ngoId) {

        List<Integer> donationIds = new ArrayList<>();

        String sql = "SELECT donation_id FROM donation_decisions "
                   + "WHERE ngo_id = ? AND decision = 'ACCEPTED' "
                   + "ORDER BY decision_date DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, ngoId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                donationIds.add(rs.getInt("donation_id"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return donationIds;
    }
 // Get NGO profile using NGO ID
    public NGO getNGOById(int ngoId) {

        NGO ngo = null;

        String sql = "SELECT * FROM ngos WHERE ngo_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, ngoId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {

                ngo = new NGO();

                ngo.setNgoId(rs.getInt("ngo_id"));
                ngo.setUserId(rs.getInt("user_id"));

                ngo.setOrganizationName(
                        rs.getString("organization_name"));

                ngo.setRegistrationNumber(
                        rs.getString("registration_number"));

                ngo.setContactPerson(
                        rs.getString("contact_person"));

                ngo.setPhone(rs.getString("phone"));

                ngo.setAddress(rs.getString("address"));

                ngo.setCity(rs.getString("city"));

                ngo.setState(rs.getString("state"));

                ngo.setPincode(rs.getString("pincode"));

                ngo.setVerificationStatus(
                        rs.getString("verification_status"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return ngo;
    }
}

