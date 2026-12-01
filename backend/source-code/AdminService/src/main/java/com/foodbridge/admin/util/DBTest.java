
package com.foodbridge.admin.util;

import java.sql.Connection;

public class DBTest {

    public static void main(String[] args) {

        try {
            Connection con = DBConnection.getConnection();

            System.out.println("Admin DB Connected!");

            con.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
