/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mapademo;

import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import upv.ipc.sportlib.MapRegion;
import upv.ipc.sportlib.SportActivityApp;

/**
 *
 * @author Javier
 */
public class MapManagerController implements Initializable{
    @FXML private TextField txtNombre, txtLatMin, txtLatMax, txtLongMin, txtLongMax;
    @FXML private Label lblFichero;
    @FXML
    private Button btnGuardar, btnSeleccionar, btnCancelar;
    private File file;

    private final SportActivityApp app = SportActivityApp.getInstance();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblFichero.setText("Ningún fichero seleccionado");
    }

    @FXML
    private void seleccionarImagen() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Seleccionar imagen del mapa");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Imágenes JPG", "*.jpg", "*.jpeg")
        );
        file = fc.showOpenDialog(txtNombre.getScene().getWindow());
        if (file != null) {
            lblFichero.setText(file.getName());
        }
    }

    @FXML
    private void guardarMapa() {
        // 1. Validar que hay fichero y nombre
        if (file == null || txtNombre.getText().isBlank()) {
            new Alert(Alert.AlertType.ERROR, "Debes introducir un nombre y seleccionar una imagen").showAndWait();
            return; // <-- AÑADIDO: Detiene la ejecución si hay error
        }

        try {
            double latMin = Double.parseDouble(txtLatMin.getText());
            double latMax = Double.parseDouble(txtLatMax.getText());
            double lonMin = Double.parseDouble(txtLongMin.getText());
            double lonMax = Double.parseDouble(txtLongMax.getText());

            // 2. Validar coherencia de coordenadas
            if (latMin >= latMax || lonMin >= lonMax) {
                new Alert(Alert.AlertType.ERROR, "Las coordenadas mínimas deben ser menores a las máximas").showAndWait();
                return; // <-- AÑADIDO: Detiene la ejecución si las coordenadas son inválidas
            }

            // 3. Guardar en la base de datos [cite: 276]
            MapRegion region = app.addMapRegion(
                    txtNombre.getText().trim(),
                    file,
                    latMin,
                    latMax,
                    lonMin,
                    lonMax
            );

            if (region != null) {
                new Alert(Alert.AlertType.INFORMATION, "Mapa " + region.getName() + " añadido correctamente").showAndWait();
                limpiarFormulario();
            } else {
                new Alert(Alert.AlertType.ERROR, "No se pudo añadir el mapa").showAndWait();
            }
        } catch (NumberFormatException nfe) {
            new Alert(Alert.AlertType.ERROR, "Las coordenadas deben ser números con decimales").showAndWait();
        }
    }

    @FXML
    private void cancelar() {
        limpiarFormulario();
    }

    private void limpiarFormulario() {
        txtNombre.clear();
        txtLatMin.clear();
        txtLatMax.clear();
        txtLongMin.clear();
        txtLongMax.clear();
        lblFichero.setText("Ningún fichero seleccionado");
        file = null;
    }
}
