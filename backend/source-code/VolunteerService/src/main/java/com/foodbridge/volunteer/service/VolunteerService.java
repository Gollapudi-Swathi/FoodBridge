
package com.foodbridge.volunteer.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import com.foodbridge.volunteer.model.Volunteer;
import com.foodbridge.volunteer.util.DBConnection;

public class VolunteerService {

    // Register or update volunteer profile
    public boolean saveVolunteer(Volunteer volunteer) {

        Volunteer existing =
                getVolunteerByUserId(volunteer.getUserId());

        if (existing == null) {
            return registerVolunteer(volunteer);
        }

        String query = "UPDATE volunteers SET "
                + "full_name=?, phone=?, email=?, address=?, "
                + "city=?, state=?, pincode=?, service_area=?, "
                + "date_of_birth=?, skills=?, preferred_days=?, "
                + "experience=?, availability_status=? "
                + "WHERE user_id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            setProfileParameters(ps, volunteer);

            ps.setInt(14, volunteer.getUserId());

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Register a new volunteer
    public boolean registerVolunteer(Volunteer volunteer) {

        String query = "INSERT INTO volunteers "
                + "(user_id, full_name, phone, email, address, "
                + "city, state, pincode, service_area, date_of_birth, "
                + "skills, preferred_days, experience, availability_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, volunteer.getUserId());
            ps.setString(2, volunteer.getFullName());
            ps.setString(3, volunteer.getPhone());
            ps.setString(4, volunteer.getEmail());
            ps.setString(5, volunteer.getAddress());
            ps.setString(6, volunteer.getCity());
            ps.setString(7, volunteer.getState());
            ps.setString(8, volunteer.getPincode());
            ps.setString(9, volunteer.getServiceArea());
            ps.setDate(10, volunteer.getDateOfBirth());
            ps.setString(11, volunteer.getSkills());
            ps.setString(12, volunteer.getPreferredDays());
            ps.setString(13, volunteer.getExperience());

            String status = volunteer.getAvailabilityStatus();

            if (status == null || status.trim().isEmpty()) {
                status = "AVAILABLE";
            }

            ps.setString(14, status);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Set update parameters
    private void setProfileParameters(
            PreparedStatement ps, Volunteer volunteer) throws Exception {

        ps.setString(1, volunteer.getFullName());
        ps.setString(2, volunteer.getPhone());
        ps.setString(3, volunteer.getEmail());
        ps.setString(4, volunteer.getAddress());
        ps.setString(5, volunteer.getCity());
        ps.setString(6, volunteer.getState());
        ps.setString(7, volunteer.getPincode());
        ps.setString(8, volunteer.getServiceArea());
        ps.setDate(9, volunteer.getDateOfBirth());
        ps.setString(10, volunteer.getSkills());
        ps.setString(11, volunteer.getPreferredDays());
        ps.setString(12, volunteer.getExperience());

        String status = volunteer.getAvailabilityStatus();

        if (status == null || status.trim().isEmpty()) {
            status = "AVAILABLE";
        }

        ps.setString(13, status);
    }

    // Get volunteer profile using user ID
    public Volunteer getVolunteerByUserId(int userId) {

        String query =
                "SELECT * FROM volunteers WHERE user_id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapVolunteer(rs);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    // Convert database row into Volunteer object
    private Volunteer mapVolunteer(ResultSet rs) throws Exception {

        Volunteer volunteer = new Volunteer();

        volunteer.setVolunteerId(rs.getInt("volunteer_id"));
        volunteer.setUserId(rs.getInt("user_id"));

        volunteer.setFullName(rs.getString("full_name"));
        volunteer.setPhone(rs.getString("phone"));
        volunteer.setEmail(rs.getString("email"));

        volunteer.setAddress(rs.getString("address"));
        volunteer.setCity(rs.getString("city"));
        volunteer.setState(rs.getString("state"));
        volunteer.setPincode(rs.getString("pincode"));

        volunteer.setServiceArea(rs.getString("service_area"));
        volunteer.setDateOfBirth(rs.getDate("date_of_birth"));

        volunteer.setSkills(rs.getString("skills"));
        volunteer.setPreferredDays(rs.getString("preferred_days"));
        volunteer.setExperience(rs.getString("experience"));

        volunteer.setAvailabilityStatus(
                rs.getString("availability_status"));

        volunteer.setCreatedAt(rs.getTimestamp("created_at"));

        return volunteer;
    }

    // Get all available volunteers
    public List<Volunteer> getAvailableVolunteers() {

        List<Volunteer> volunteers = new ArrayList<>();

        String query = "SELECT * FROM volunteers "
                + "WHERE availability_status='AVAILABLE'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                volunteers.add(mapVolunteer(rs));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return volunteers;
    }
 // Update volunteer availability after assignment
    public boolean updateAvailability(int volunteerId, String status) {

        String query = "UPDATE volunteers SET availability_status=? "
                     + "WHERE volunteer_id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, status);
            ps.setInt(2, volunteerId);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
 // Get volunteer details using volunteer ID
    public Volunteer getVolunteerById(int volunteerId) {

        String query = "SELECT * FROM volunteers WHERE volunteer_id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, volunteerId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapVolunteer(rs);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }
}
