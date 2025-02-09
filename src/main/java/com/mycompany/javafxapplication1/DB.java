package com.mycompany.javafxapplication1;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.*;
import java.util.Arrays;
import java.util.Base64;
import static java.util.Objects.hash;
import java.util.Random;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class DB {
    private String fileName = "jdbc:sqlite:comp20081.db";
    private int timeout = 30;
    private String dataBaseTableName = "Users";
    private Connection connection = null;
    private String saltValue;

    public DB() {
        try {
            Class.forName("org.sqlite.JDBC");

            File fp = new File(".salt");
            if (!fp.exists()) {
                saltValue = getSaltvalue(30);
                try (FileWriter myWriter = new FileWriter(fp)) {
                    myWriter.write(saltValue);
                }
            } else {
                try (Scanner myReader = new Scanner(fp)) {
                    if (myReader.hasNextLine()) {
                        saltValue = myReader.nextLine();
                    }
                }
            }

        } catch (ClassNotFoundException | IOException e) {
            e.printStackTrace();
        }
    }

    public void createTable() {
        try {
            connection = DriverManager.getConnection(fileName);
            Statement statement = connection.createStatement();
            statement.setQueryTimeout(timeout);

            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + dataBaseTableName +
                    " (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT UNIQUE, password TEXT)");

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeConnection();
        }
    }
    
    public String generateSecurePassword(String password) throws InvalidKeySpecException {
    byte[] securePassword = hash(password.toCharArray(), saltValue.getBytes());
    return Base64.getEncoder().encodeToString(securePassword);
    
   
}
    
    /** Ensures the SharedFiles table exists */
    public void createSharedFilesTable() {
        try {
            connection = DriverManager.getConnection(fileName);
            Statement statement = connection.createStatement();
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS SharedFiles (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "file_name TEXT, " +
                    "owner TEXT, " +
                    "shared_with TEXT, " +
                    "permissions TEXT)");
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeConnection();
        }
    }




  public void addDataToDB(String user, String password, String role) throws InvalidKeySpecException {
    try {
        connection = DriverManager.getConnection(fileName);
        String hashedPassword = generateSecurePassword(password);

        // Store username, password, and role uniquely
        String query = "INSERT INTO Users (name, password, role) VALUES (?, ?, ?)";
        PreparedStatement preparedStatement = connection.prepareStatement(query);
        preparedStatement.setString(1, user);
        preparedStatement.setString(2, hashedPassword);
        preparedStatement.setString(3, role);
        preparedStatement.executeUpdate();

        System.out.println("User registered: " + user + " as " + role);

    } catch (SQLException e) {
        if (e.getMessage().contains("UNIQUE constraint failed")) {
            System.out.println("Error: Username already exists for this role.");
        }
        e.printStackTrace();
    } finally {
        closeConnection();
    }
}
  
  /** Retrieves the list of files shared with a specific user */
public ObservableList<String> getSharedFilesForUser(String username) {
    ObservableList<String> sharedFiles = FXCollections.observableArrayList();
    try {
        connection = DriverManager.getConnection(this.fileName);
        String query = "SELECT file_name FROM SharedFiles WHERE shared_with = ?";
        PreparedStatement preparedStatement = connection.prepareStatement(query);
        preparedStatement.setString(1, username);
        ResultSet rs = preparedStatement.executeQuery();

        while (rs.next()) {
            sharedFiles.add(rs.getString("file_name"));
        }
    } catch (SQLException e) {
        e.printStackTrace();
    } finally {
        closeConnection();
    }
    return sharedFiles;
}








public boolean validateUser(String user, String pass, String role) throws InvalidKeySpecException {
    boolean isValid = false;
    try {
        connection = DriverManager.getConnection(fileName);

        // Ensure role is not null before querying
        if (role == null || role.isEmpty()) {
            System.out.println("Error: Role is null during login attempt.");
            return false;
        }

        // Check username, password, and role
        String query = "SELECT password FROM Users WHERE name = ? AND role = ?";
        PreparedStatement preparedStatement = connection.prepareStatement(query);
        preparedStatement.setString(1, user);
        preparedStatement.setString(2, role);
        ResultSet rs = preparedStatement.executeQuery();

        if (rs.next()) {
            String storedHashedPassword = rs.getString("password");
            String inputHashedPassword = generateSecurePassword(pass);

            if (storedHashedPassword.equals(inputHashedPassword)) {
                isValid = true;
            }
        }

        System.out.println("Login Attempt: Username=" + user + ", Role=" + role + " -> " + (isValid ? "Success" : "Failed"));

    } catch (SQLException e) {
        e.printStackTrace();
    } finally {
        closeConnection();
    }
    return isValid;
}



    
    public boolean userExists(String user, String role) {
    boolean exists = false;
    try {
        connection = DriverManager.getConnection(fileName);
        Statement statement = connection.createStatement();
        statement.setQueryTimeout(timeout);

        ResultSet rs = statement.executeQuery("SELECT * FROM " + dataBaseTableName +
                " WHERE name='" + user + "' AND role='" + role + "'");

        if (rs.next()) {
            exists = true;
        }

    } catch (SQLException e) {
        e.printStackTrace();
    } finally {
        closeConnection();
    }
    return exists;
}



    public void deleteUser(String username) {
        try {
            connection = DriverManager.getConnection(fileName);
            Statement statement = connection.createStatement();
            statement.setQueryTimeout(timeout);

            statement.executeUpdate("DELETE FROM " + dataBaseTableName + " WHERE name='" + username + "'");

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeConnection();
        }
    }

    public void updateUser(String username, String newPassword) {
        try {
            connection = DriverManager.getConnection(fileName);
            Statement statement = connection.createStatement();
            statement.setQueryTimeout(timeout);

            String hashedPassword = generateSecurePassword(newPassword);
            statement.executeUpdate("UPDATE " + dataBaseTableName +
                    " SET password='" + hashedPassword + "' WHERE name='" + username + "'");

        } catch (SQLException | InvalidKeySpecException e) {
            e.printStackTrace();
        } finally {
            closeConnection();
        }
    }
    
    public void shareFile(String fileName, String owner, String sharedWith, String permissions) {
    try {
        connection = DriverManager.getConnection(this.fileName);
        PreparedStatement preparedStatement = connection.prepareStatement(
                "INSERT INTO SharedFiles (file_name, owner, shared_with, permissions) VALUES (?, ?, ?, ?)"
        );
        preparedStatement.setString(1, fileName);
        preparedStatement.setString(2, owner);
        preparedStatement.setString(3, sharedWith);
        preparedStatement.setString(4, permissions);
        preparedStatement.executeUpdate();
    } catch (SQLException e) {
        e.printStackTrace();
    } finally {
        closeConnection();
    }
}

    
  public String getFilePermissions(String fileName, String username) {
    String permissions = null;
    try {
        connection = DriverManager.getConnection(this.fileName);
        PreparedStatement preparedStatement = connection.prepareStatement(
                "SELECT permissions FROM SharedFiles WHERE file_name = ? AND shared_with = ?"
        );
        preparedStatement.setString(1, fileName);
        preparedStatement.setString(2, username);
        ResultSet rs = preparedStatement.executeQuery();

        if (rs.next()) {
            permissions = rs.getString("permissions");
        }
    } catch (SQLException e) {
        e.printStackTrace();
    } finally {
        closeConnection();
    }
    return permissions;
}





    public ObservableList<User> getDataFromTable() {
        ObservableList<User> result = FXCollections.observableArrayList();
        try {
            connection = DriverManager.getConnection(fileName);
            Statement statement = connection.createStatement();
            statement.setQueryTimeout(timeout);
            ResultSet rs = statement.executeQuery("SELECT name, password FROM " + dataBaseTableName);

            while (rs.next()) {
                result.add(new User(rs.getString("name"), rs.getString("password")));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeConnection();
        }
        return result;
    }

    private String getSaltvalue(int length) {
        String characters = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        StringBuilder salt = new StringBuilder();
        Random random = new SecureRandom();

        for (int i = 0; i < length; i++) {
            salt.append(characters.charAt(random.nextInt(characters.length())));
        }

        return salt.toString();
    }

    private void closeConnection() {
        try {
            if (connection != null) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
    }
    
    private byte[] hash(char[] password, byte[] salt) throws InvalidKeySpecException {
    PBEKeySpec spec = new PBEKeySpec(password, salt, 10000, 256);
    Arrays.fill(password, Character.MIN_VALUE);

    try {
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
        return skf.generateSecret(spec).getEncoded();
    } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
        throw new AssertionError("Error while hashing password: " + e.getMessage(), e);
    } finally {
        spec.clearPassword();
    }
    
    }
}
    
 


