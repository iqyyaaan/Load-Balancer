package com.mycompany.javafxapplication1;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.*;
import java.util.List;
import java.util.Optional;
import javafx.collections.ObservableList;

public class FileManagementController {

    @FXML
    private TextField selectedFileTextField;
    
    @FXML
private Button viewSharedFilesBtn;
    
    @FXML
private Button viewLoadBalancerBtn;

    
    


    
    

    
    @FXML
private Button shareFileBtn;


    @FXML
    private Button editFileBtn, deleteFileBtn;

    private File selectedFile;
    
    @FXML
private Button backBtn;

@FXML
private void handleSelectFile() {
    FileChooser fileChooser = new FileChooser();
    fileChooser.setTitle("Select a File");
    fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));

    String loggedInUser = App.getLoggedInUser();
    String userRole = App.getUserRole();

    File file = fileChooser.showOpenDialog(null);

    if (file != null) {
        selectedFile = file;
        selectedFileTextField.setText(file.getName());

        DB database = new DB();

        // Admins always have full access
        if (userRole.equalsIgnoreCase("admin")) {
            editFileBtn.setDisable(false);
            deleteFileBtn.setDisable(false);
            showFileContent(selectedFile, false);
            return;
        }

        // Check if the file belongs to the logged-in user
        if (file.getName().startsWith(loggedInUser + "_")) {
            editFileBtn.setDisable(false);
            deleteFileBtn.setDisable(false);
            showFileContent(selectedFile, false);
            return;
        }

        // Check if the file is shared with the user
        String permissions = database.getFilePermissions(file.getName(), loggedInUser);

        if (permissions == null) {
            showAlert("Access Denied", "You do not have permission to access this file.");
            return;
        }

        boolean canWrite = permissions.equalsIgnoreCase("Write") || permissions.equalsIgnoreCase("Read & Write");

        if (!canWrite) {
            editFileBtn.setDisable(true);
            deleteFileBtn.setDisable(true);
            showFileContent(selectedFile, true);
            showAlert("Read-Only Access", "You can only read this file.");
        } else {
            editFileBtn.setDisable(false);
            deleteFileBtn.setDisable(false);
            showFileContent(selectedFile, false);
        }
    }
}





private void showFileContent(File file, boolean readOnly) {
    TextArea textArea = new TextArea();
    textArea.setWrapText(true);
    textArea.setPrefSize(400, 300);
    textArea.setEditable(!readOnly); // Disable editing if read-only

    try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
        StringBuilder content = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            content.append(line).append("\n");
        }
        textArea.setText(content.toString());
    } catch (IOException e) {
        e.printStackTrace();
        showAlert("Error", "Could not read the file.");
    }

    Dialog<ButtonType> dialog = new Dialog<>();
    dialog.setTitle(readOnly ? "View File (Read-Only)" : "Edit File");
    dialog.getDialogPane().setContent(textArea);
    dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

    dialog.showAndWait().ifPresent(response -> {
        if (response == ButtonType.OK && !readOnly) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
                writer.write(textArea.getText());
                showAlert("Success", "File updated successfully!");
            } catch (IOException e) {
                e.printStackTrace();
                showAlert("Error", "Could not update file.");
            }
        }
    });
}




 @FXML
private void handleCreateFile() {
    TextInputDialog dialog = new TextInputDialog();
    dialog.setTitle("Create New File");
    dialog.setHeaderText("Enter the name of the new file:");
    dialog.setContentText("Filename:");

    Optional<String> result = dialog.showAndWait();
    result.ifPresent(filename -> {
        File directory = new File("storage");
        if (!directory.exists()) {
            directory.mkdir(); // Ensure storage directory exists
        }

        String userRole = App.getUserRole();
        String loggedInUser = App.getLoggedInUser();

        // Prefix filename with the username for standard users
        if (userRole.equalsIgnoreCase("standard")) {
            filename = loggedInUser + "_" + filename;
        }

        File newFile = new File(directory, filename + ".txt");
        try {
            if (newFile.createNewFile()) {
                showAlert("Success", "File created: " + newFile.getAbsolutePath());
            } else {
                showAlert("Error", "File already exists.");
            }
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Could not create file.");
        }
    });




}


    @FXML
    private void handleEditFile() {
        if (selectedFile == null) {
            showAlert("Error", "No file selected.");
            return;
        }

        TextArea textArea = new TextArea();
        textArea.setWrapText(true);
        textArea.setPrefSize(400, 300);

        try {
            BufferedReader reader = new BufferedReader(new FileReader(selectedFile));
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            reader.close();
            textArea.setText(content.toString());
        } catch (IOException e) {
            e.printStackTrace();
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit File");
        dialog.getDialogPane().setContent(textArea);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try (BufferedWriter writer = new BufferedWriter(new FileWriter(selectedFile))) {
                    writer.write(textArea.getText());
                    showAlert("Success", "File updated successfully!");
                } catch (IOException e) {
                    e.printStackTrace();
                    showAlert("Error", "Could not update file.");
                }
            }
        });
    }

  @FXML
private void handleDeleteFile() {
    if (selectedFile == null) {
        showAlert("Error", "No file selected.");
        return;
    }

    String userRole = App.getUserRole();
    String loggedInUser = App.getLoggedInUser();

    // Standard users can only delete files they created
    if (userRole.equalsIgnoreCase("standard") && !selectedFile.getName().startsWith(loggedInUser)) {
        showAlert("Permission Denied", "You can only delete files you created.");
        return;
    }

    Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this file?",
            ButtonType.YES, ButtonType.NO);
    alert.showAndWait().ifPresent(response -> {
        if (response == ButtonType.YES) {
            if (selectedFile.delete()) {
                showAlert("Success", "File deleted successfully.");
                selectedFileTextField.clear();
                editFileBtn.setDisable(true);
                deleteFileBtn.setDisable(true);
            } else {
                showAlert("Error", "Could not delete file.");
            }
        }
    });
    

}


    @FXML
    private void handleBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("secondary.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) backBtn.getScene().getWindow();
            Scene scene = new Scene(root, 640, 480);
            stage.setScene(scene);
            stage.setTitle("User Dashboard");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }




@FXML
private void handleShareFile() {
    if (selectedFile == null) {
        showAlert("Error", "No file selected.");
        return;
    }

    String loggedInUser = App.getLoggedInUser();
    String fileName = selectedFile.getName();
    String userRole = App.getUserRole();

    TextInputDialog userDialog = new TextInputDialog();
    userDialog.setTitle("Share File");
    userDialog.setHeaderText("Enter the username of the user to share with:");
    Optional<String> userResult = userDialog.showAndWait();

    if (userResult.isEmpty()) {
        showAlert("Error", "No user entered.");
        return;
    }

    String sharedWithUser = userResult.get();
    DB database = new DB();
    String permissions;

    // Standard Users always share with Read & Write access
    if (userRole.equalsIgnoreCase("standard")) {
        permissions = "Read & Write";
    } else { 
        // Admins can now only choose "Read" or "Read & Write"
        ChoiceDialog<String> permissionDialog = new ChoiceDialog<>("Read", "Read", "Read & Write");
        permissionDialog.setTitle("Set Permissions");
        permissionDialog.setHeaderText("Choose permissions for the shared user:");
        Optional<String> permissionResult = permissionDialog.showAndWait();

        if (permissionResult.isEmpty()) {
            showAlert("Error", "No permission selected.");
            return;
        }
        permissions = permissionResult.get();
    }

    // Store shared file in DB
    database.shareFile(fileName, loggedInUser, sharedWithUser, permissions);

    showAlert("Success", "File shared with " + sharedWithUser + " with " + permissions + " permissions.");

    // Ensure the owner keeps full access
    editFileBtn.setDisable(false);
    deleteFileBtn.setDisable(false);
}

@FXML
private void handleViewSharedFiles() {
    try {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("sharedfiles.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) viewSharedFilesBtn.getScene().getWindow();
        Scene scene = new Scene(root, 640, 480);
        stage.setScene(scene);
        stage.setTitle("Shared Files");
    } catch (IOException e) {
        e.printStackTrace();
        showAlert("Error", "Failed to open Shared Files page.");
    }
}

@FXML
private void handleUploadFile() {
    FileChooser fileChooser = new FileChooser();
    fileChooser.setTitle("Select a File to Upload");

    File file = fileChooser.showOpenDialog(null);

    if (file != null) {
        handleFileRequest(file);
    } else {
        showAlert("Error", "No file selected.");
    }
}


private void handleFileRequest(File file) {
    if (file == null) {
        showAlert("Error", "No file selected.");
        return;
    }

    System.out.println("Saving " + file.getName() + " locally...");

    // Define the directory where files should be stored
    File destinationDir = new File("local_storage"); 
    if (!destinationDir.exists()) {
        destinationDir.mkdirs(); // Create the directory if it doesn't exist
    }

    // Copy the file to the destination folder
    File destinationFile = new File(destinationDir, file.getName());
    try (InputStream in = new FileInputStream(file);
         OutputStream out = new FileOutputStream(destinationFile)) {

        byte[] buffer = new byte[1024];
        int bytesRead;
        while ((bytesRead = in.read(buffer)) != -1) {
            out.write(buffer, 0, bytesRead);
        }

        showAlert("Success", "File saved successfully to: " + destinationFile.getAbsolutePath());

    } catch (IOException e) {
        e.printStackTrace();
        showAlert("Error", "Failed to save file.");
    }
}





private void sendFileRequest(String storageURL, String fileName) {
    try {
        System.out.println("Sending request to: " + storageURL + fileName);
        java.net.URL url = new java.net.URL(storageURL + fileName);
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");

        int responseCode = conn.getResponseCode();
        System.out.println("Response Code: " + responseCode);

    } catch (Exception e) {
        e.printStackTrace();
        showAlert("Error", "Failed to send request to Load Balancer.");
    }
}
}


    









