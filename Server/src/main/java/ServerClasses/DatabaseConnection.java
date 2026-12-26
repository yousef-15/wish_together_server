/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ServerClasses;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 *
 * @author HP
 */
public class DatabaseConnection {
    private static final String URL = "jdbc:derby:wishTogether;create=true";
    
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL,"root","root");
    }
}
