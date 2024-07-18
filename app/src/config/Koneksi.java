/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author Lenovo
 */
public class Koneksi {

    private static Connection connection;

    public static Connection getConnection()throws ClassNotFoundException {
        if (connection == null) {
            try {
                String url = "jdbc:mysql://localhost:8889/PointOfSale";
                String user = "root";
                String pass = "root";
                DriverManager.registerDriver(new com.mysql.jdbc.Driver());
                connection = (Connection) DriverManager.getConnection(url, user, pass);
                System.out.println("Berhasil terkoneksi");
            } catch (SQLException ex) {
                Logger.getLogger(Koneksi.class.getName()).log(Level.SEVERE, null, ex);
            }

        }
        return connection;
    }
    
//    public static void main(String[] args) {
//        try {
//            
//            getConnection();
//        } catch (ClassNotFoundException ex) {
//            Logger.getLogger(Koneksi.class.getName()).log(Level.SEVERE, null, ex);
//        }
//    }
}
