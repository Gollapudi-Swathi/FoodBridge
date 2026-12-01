
package com.foodbridge.distribution.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL =
        "jdbc:mysql://gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000/distribution_db?sslMode=VERIFY_IDENTITY";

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
}
