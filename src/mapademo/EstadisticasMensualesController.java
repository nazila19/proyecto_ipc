/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package mapademo;

import java.net.URL;
import java.time.Duration;
import java.util.List;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import upv.ipc.sportlib.Activity;

/**
 * FXML Controller class
 *
 * @author jordi
 */
public class EstadisticasMensualesController implements Initializable {

    @FXML
    private Label labelDistanciaTotal;
    @FXML
    private Label labelTiempoTotal;
    @FXML
    private Label labelAscensoTotal;
    @FXML
    private Label labelDescensoTotal;
    
    @FXML
    private BarChart<String, Number> graficaMes;

    /**
     * Initializes the controller class.
     */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        graficaMes.setAnimated(false);
    }    
    
    public void cargarDatosMensuales(List<Activity> actividadesMes) {
        if (actividadesMes == null || actividadesMes.isEmpty()) {
            return;
        }

        double distanciaTotal = 0.0;
        double ascensoTotal = 0.0;
        double descensoTotal = 0.0;
        Duration tiempoTotal = Duration.ZERO; 

        double[] distanciaPorSemana = new double[4];
        
        int actividadesPorSemana = (int) Math.ceil((double) actividadesMes.size() / 4.0);

        for (int i = 0; i < actividadesMes.size(); i++) {
            Activity act = actividadesMes.get(i);
            
            double distKm = act.getTotalDistance() / 1000.0;
            distanciaTotal += distKm;
            ascensoTotal += act.getElevationGain();
            descensoTotal += act.getElevationLoss();
            tiempoTotal = tiempoTotal.plus(act.getDuration()); 

           
            int indiceSemana = Math.min(3, i / actividadesPorSemana); 
            distanciaPorSemana[indiceSemana] += distKm;
        }

        
        labelDistanciaTotal.setText(String.format("%.2f km", distanciaTotal));
        labelAscensoTotal.setText(String.format("%.0f m", ascensoTotal));
        labelDescensoTotal.setText(String.format("%.0f m", descensoTotal));
        
       
        long horas = tiempoTotal.toHours();
        long minutos = tiempoTotal.toMinutes() % 60; 
        labelTiempoTotal.setText(String.format("%d h %02d min", horas, minutos));
        
        
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName("Kilómetros acumulados");
        
       
        serie.getData().add(new XYChart.Data<>("Semana 1", distanciaPorSemana[0]));
        serie.getData().add(new XYChart.Data<>("Semana 2", distanciaPorSemana[1]));
        serie.getData().add(new XYChart.Data<>("Semana 3", distanciaPorSemana[2]));
        serie.getData().add(new XYChart.Data<>("Semana 4", distanciaPorSemana[3]));

        
        graficaMes.getData().clear();
        graficaMes.getData().add(serie);
    }
}