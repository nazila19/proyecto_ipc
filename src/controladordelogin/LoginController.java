/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controladordelogin;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import upv.ipc.sportlib.SportActivityApp;
import java.io.IOException;
import java.util.List;


public class LoginController {

    @FXML
    private TextField usuarioField;
    @FXML
    private PasswordField contraseñaField;
    @FXML
    private Button botonIniciar;
    @FXML
    private Label mensajeLabel;
    @FXML
    private Button cancelarBoton;

    private final SportActivityApp app =
            SportActivityApp.getInstance();
    private final List<String> sessionHistory = new java.util.ArrayList<>();
    
    @FXML
    private void goToRegister(ActionEvent event) {
        
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/registerfxml/register.fxml")
            );

            Parent root = loader.load();

            Stage stage = (Stage) usuarioField.getScene().getWindow();
            stage.setScene(new Scene(root));

        } catch (IOException e) {
            e.printStackTrace();
            mensajeLabel.setText("Error al abrir registro");
            mensajeLabel.setStyle("-fx-text-fill: red;");
        }
    }

    @FXML
    private void onLogin(ActionEvent event) {
        String nick = usuarioField.getText();
        String pass = contraseñaField.getText();
        
        if (nick == null || nick.isBlank() || pass == null || pass.isBlank()) {
            mensajeLabel.setStyle("-fx-text-fill: red;");
            mensajeLabel.setText("Por favor, completa todos los campos");
            mensajeLabel.setOpacity(1);
            return;
        }
        
        boolean ok = app.login(nick, pass);

        if (ok) {
            sessionHistory.add("Login: " + java.time.LocalDateTime.now());
            
            mensajeLabel.setStyle("-fx-text-fill: green;");
            mensajeLabel.setText("Inicio de sesión correcto");
            mensajeLabel.setOpacity(1);

            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/mapademo/FXMLDocument.fxml")
                );

                Parent root = loader.load();

                Stage stage = (Stage) usuarioField.getScene().getWindow();
                stage.setScene(new Scene(root));
                stage.show();

            } catch (IOException e) {
                e.printStackTrace();
                mensajeLabel.setText("Error al cargar pantalla principal");
                mensajeLabel.setStyle("-fx-text-fill: red;");
            }

        } else {
            mensajeLabel.setStyle("-fx-text-fill: red;");
            mensajeLabel.setText("Usuario o contraseña incorrectos");
            mensajeLabel.setOpacity(1);
        }
    }
    
}
