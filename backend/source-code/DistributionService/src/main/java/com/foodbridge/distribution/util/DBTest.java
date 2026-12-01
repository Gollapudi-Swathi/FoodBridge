
package com.foodbridge.distribution.util;

import java.sql.Connection;

public class DBTest {

    public static void main(String[] args) {

        try {
            Connection con = DBConnection.getConnection();

            System.out.println("Distribution DB Connected!");

            con.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
