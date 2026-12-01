
package com.foodbridge.donation.util;

import java.sql.Connection;

public class DBTest {

    public static void main(String[] args) {

        try {
            Connection donation = DBConnection.getConnection();
            System.out.println("Donation DB Connected!");

            Connection user = UserDBConnection.getConnection();
            System.out.println("User DB Connected!");

            donation.close();
            user.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
