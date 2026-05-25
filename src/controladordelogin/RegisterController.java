/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controladordelogin;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.io.IOException;
import upv.ipc.sportlib.SportActivityApp;
import upv.ipc.sportlib.User;

public class RegisterController {

    @FXML
    private ImageView avatarPreview;
    @FXML
    private PasswordField contraseñaField1;
    @FXML
    private TextField usuarioField1;
    @FXML
    private PasswordField contraseñaField2;
    @FXML
    private Label mensajeLabel1;
    @FXML
    private TextField correoField;
    @FXML
    private DatePicker birthField;

    
    private final SportActivityApp app =
            SportActivityApp.getInstance();
    private Image avatar;
    private String avatarPath = null; 
     
    @FXML
    private void onSelectAvatar(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Imagenes", "*.png", "*.jpg", "*.jpeg")
        );

        File file = fileChooser.showOpenDialog(null);

        if (file != null) {
            avatarPath = file.toURI().toString();

            avatar = new Image(avatarPath);
            avatarPreview.setImage(avatar);
        }
    }

    @FXML
    private void goToRegister(ActionEvent event) {
    }

    @FXML
    private void goToLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/loginfxml/login.fxml")
            );

            Parent root = loader.load();

            Stage stage = (Stage) usuarioField1.getScene().getWindow();
            stage.setScene(new Scene(root));

        } catch (IOException e) {
            e.printStackTrace();
        } 
    }

    @FXML
    private void onRegister(ActionEvent event) {
        String nick = usuarioField1.getText();
        String email = correoField.getText();
        String pass1 = contraseñaField1.getText();
        String pass2 = contraseñaField2.getText();
        LocalDate birth = birthField.getValue();
        if (nick.isBlank() || email.isBlank() || pass1.isBlank() || pass2.isBlank() || birth == null) {
            show("Completa todos los campos", "red");
            return;
        }
        if (!pass1.equals(pass2)) {
            show("Las contraseñas no coinciden", "red");
            return;
        }
        if (!User.checkNickName(nick)) {
            show("Nickname inválido", "red");
            return;
        }

        if (!User.checkEmail(email)) {
            show("Email inválido", "red");
            return;
        }

        if (!User.checkPassword(pass1)) {
            show("Contraseña inválida", "red");
            return;
        }
        if (!User.isOlderThan(birth, 12)) {
            show("Debes tener más de 12 años", "red");
            return;
        }
        boolean ok = app.registerUser(nick, email, pass1, birth, avatarPath);

        if (ok) {
            show("Registro correcto", "green");

            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/loginfxml/login.fxml")
                );

                Parent root = loader.load();

                Stage stage = (Stage) usuarioField1.getScene().getWindow();
                stage.setScene(new Scene(root));

            } catch (IOException e) {
                e.printStackTrace();
                show("Error al ir al login", "red");
            }

        } else {
            show("El usuario ya existe", "red");
        }
    }
    private void show(String msg, String color) {
    mensajeLabel1.setText(msg);
    mensajeLabel1.setStyle("-fx-text-fill: " + color + ";");
    mensajeLabel1.setOpacity(1);
}
}
