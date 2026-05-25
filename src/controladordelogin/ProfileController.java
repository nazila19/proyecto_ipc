/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controladordelogin;

import java.io.File;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import upv.ipc.sportlib.SportActivityApp;
import upv.ipc.sportlib.User;

public class ProfileController implements Initializable {

    @FXML private ImageView avatarPreview;
    @FXML private PasswordField contraseñaField1;
    @FXML private TextField usuarioField1;
    @FXML private PasswordField contraseñaField2;
    @FXML private Label mensajeLabel1;
    @FXML private TextField correoField;
    @FXML private DatePicker birthField;

    private SportActivityApp app = SportActivityApp.getInstance();
    private String avatarPath = null; 

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Cargar los datos del usuario actual al abrir la pantalla
        User currentUser = app.getCurrentUser();
        if (currentUser != null) {
            usuarioField1.setText(currentUser.getNickName());
            usuarioField1.setDisable(true); // El nickname no se puede modificar
            correoField.setText(currentUser.getEmail());
            birthField.setValue(currentUser.getBirthDate());
            
            if (currentUser.getAvatarPath() != null) {
                avatarPath = currentUser.getAvatarPath();
                avatarPreview.setImage(currentUser.getAvatar());
            }
        }
    }

    @FXML
    private void onSelectAvatar(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Imagenes", "*.png", "*.jpg", "*.jpeg")
        );

        File file = fileChooser.showOpenDialog(null);
        if (file != null) {
            avatarPath = file.toURI().toString();
            avatarPreview.setImage(new Image(avatarPath));
        }
    }

    @FXML
    private void onEditProfile(ActionEvent event) {
        String email = correoField.getText();
        String pass1 = contraseñaField1.getText();
        String pass2 = contraseñaField2.getText();
        LocalDate birth = birthField.getValue();

        // Validaciones básicas
        if (!pass1.equals(pass2)) {
            mostrarMensaje("Las contraseñas no coinciden", "red");
            return;
        }
        
        // Si el usuario deja la contraseña en blanco, se mantiene la actual
        String finalPass = pass1.isBlank() ? app.getCurrentUser().getPassword() : pass1;

        try {
            // Actualizar en SQLite usando la librería
            app.updateCurrentUser(email, finalPass, birth, avatarPath);
            
            // Volver a la pantalla principal
            Parent root = FXMLLoader.load(getClass().getResource("/mapademo/FXMLDocument.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));

        } catch (Exception e) {
            mostrarMensaje("Error al actualizar perfil: " + e.getMessage(), "red");
            e.printStackTrace();
        }
    }
    
    private void mostrarMensaje(String msg, String color) {
        mensajeLabel1.setText(msg);
        mensajeLabel1.setStyle("-fx-text-fill: " + color + ";");
        mensajeLabel1.setOpacity(1);
    }
}