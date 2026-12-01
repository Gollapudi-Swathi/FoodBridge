
package com.foodbridge.user.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL =
        "jdbc:mysql://gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000/user_db?sslMode=VERIFY_IDENTITY";

    private static final String USER =
        "47gAkyoyxd5XfG7.root";

    private static final String PASSWORD =
        System.getenv("TIDB_PASSWORD");

    public static Connection getConnection() throws SQLException {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            if (PASSWORD == null || PASSWORD.isEmpty()) {
                throw new SQLException("TIDB_PASSWORD environment variable is missing");
            }

            return DriverManager.getConnection(URL, USER, PASSWORD);

        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL Driver not found", e);
        }
    }
    public static void main(String[] args) {
        try {
            Connection con = getConnection();

            if (con != null) {
                System.out.println("TiDB Connected Successfully!");
                con.close();
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
