package mapademo;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polyline;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import upv.ipc.sportlib.Activity;
import upv.ipc.sportlib.Annotation;
import upv.ipc.sportlib.AnnotationType;
import upv.ipc.sportlib.GeoPoint;
import upv.ipc.sportlib.GeoUtils;
import upv.ipc.sportlib.MapProjection;
import upv.ipc.sportlib.MapRegion;
import upv.ipc.sportlib.SportActivityApp;
import upv.ipc.sportlib.TrackPoint;
import upv.ipc.sportlib.Session;

public class FXMLDocumentController implements Initializable {

    // === INYECCIONES FXML ===
    @FXML private ListView<Activity> map_listview;
    @FXML private ScrollPane map_scrollpane;
    @FXML private Slider zoom_slider;
    @FXML private Label mousePosition;
    @FXML
    private ToggleButton btnVelocidad;
    
    // Estadísticas y Gráficas
    @FXML private Label labelDistancia, labelDuracion, labelVelocidad, labelRitmo;
    @FXML private Label labelDesnivelPos, labelDesnivelNeg, labelAltMin, labelAltMax;
    @FXML private LineChart<String, Number> graficaDesnivel;
    @FXML private TextArea historial;

    // === MODELO ===
    private final SportActivityApp app = SportActivityApp.getInstance();
    private Activity currentActivity;
    private MapProjection projection;
    
    // === VISTA MAPA ===
    private Group zoomGroup;
    private Pane mapPane;
    private ContextMenu mapContextMenu;
    @FXML
    private SplitPane splitPane;

    @FXML
    private void toggleVelocidad(ActionEvent event) {
        if (currentActivity != null) {
            mostrarActividad(currentActivity);
        }
    }

    // === MÁQUINA DE ESTADOS (ANOTACIONES) ===
    private enum EstadoAnotacion {
        NINGUNO, ESPERANDO_LINEA, ESPERANDO_CIRCULO
    }
    private EstadoAnotacion estadoActual = EstadoAnotacion.NINGUNO;
    private GeoPoint primerPuntoGeo;
    private GeoPoint lastClickGeoPoint;
    private Circle puntoTemporal;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // 1. Configurar Zoom
        zoom_slider.setMin(0.5);
        zoom_slider.setMax(1.5);
        zoom_slider.setValue(1.0);
        zoom_slider.valueProperty().addListener((obs, oldVal, newVal) -> zoom((Double) newVal));

        // 2. Configurar Lista de Actividades
        map_listview.setCellFactory(listView -> new ListCell<Activity>() {
            @Override
            protected void updateItem(Activity act, boolean empty) {
                super.updateItem(act, empty);
                if (empty || act == null) {
                    setText(null);
                } else {
                    setText(act.getName() + " (" + act.getStartTime().toLocalDate() + ")");
                }
            }
        });

        // 3. Configurar Menú Contextual de Anotaciones
        MenuItem miPunto = new MenuItem("📍 Añadir Punto");
        MenuItem miTexto = new MenuItem("📝 Añadir Texto");
        MenuItem miLinea = new MenuItem("📏 Añadir Línea");
        MenuItem miCirculo = new MenuItem("⭕ Añadir Círculo");

        miPunto.setOnAction(e -> crearAnotacionPunto());
        miTexto.setOnAction(e -> crearAnotacionTexto());
        miLinea.setOnAction(e -> prepararAnotacionLinea());
        miCirculo.setOnAction(e -> prepararAnotacionCirculo());

        mapContextMenu = new ContextMenu(miPunto, miTexto, miLinea, miCirculo);

        // 4. Cargar datos
        cargarActividades();
    }

    private void cargarActividades() {
        List<Activity> acts = app.getUserActivities();
        if (acts != null) {
            map_listview.getItems().setAll(acts);
        }
    }

    // === INTERACCIÓN DEL USUARIO ===
    @FXML
    void listClicked(MouseEvent event) {
        Activity selected = map_listview.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        this.currentActivity = selected;
        mostrarActividad(selected);
        mostrarEstadisticas(selected);
        dibujarPerfilDesnivel(selected);
    }

    @FXML
    private void cambiarMapa(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Seleccionar fichero GPX");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("GPX files", "*.gpx"));

        File file = fc.showOpenDialog(zoom_slider.getScene().getWindow());
        if (file != null) {
            Activity act = app.importActivity(file);
            if (act != null) {
                cargarActividades();
                map_listview.getSelectionModel().select(act);
                listClicked(null);
            } else {
                new Alert(Alert.AlertType.ERROR, "Error al importar GPX").showAndWait();
            }
        }
    }

    @FXML
    private void abrirMapManager(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("MapManager.fxml"));
        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setTitle("Gestión de Mapas");
        stage.setScene(new Scene(root));
        stage.show();
    }

    @FXML
    private void abrirEstadisticas(ActionEvent event) throws IOException {
        // 1. Obtener todas las actividades del usuario
        List<Activity> todasLasActividades = app.getUserActivities();
        List<Activity> actividadesMes = todasLasActividades;

        // 2. Filtrar inteligentemente (Mes y año de la última actividad registrada)
        // getUserActivities() las devuelve ordenadas por fecha descendente,
        // así que la posición 0 es la más reciente.
        if (todasLasActividades != null && !todasLasActividades.isEmpty()) {
            java.time.LocalDateTime fechaUltima = todasLasActividades.get(0).getStartTime();

            actividadesMes = todasLasActividades.stream()
                    .filter(a -> a.getStartTime().getMonth() == fechaUltima.getMonth()
                    && a.getStartTime().getYear() == fechaUltima.getYear())
                    .toList();
        }

        // 3. Cargar la vista y pasar los datos
        FXMLLoader loader = new FXMLLoader(getClass().getResource("EstadisticasMensuales.fxml"));
        Parent root = loader.load();

        EstadisticasMensualesController controller = loader.getController();

        // Aquí pasamos los datos filtrados al controlador
        controller.cargarDatosMensuales(actividadesMes);

        Stage stage = new Stage();
        stage.setTitle("Estadísticas Mensuales");
        stage.setScene(new Scene(root));
        stage.show();
    }

    // === RENDERIZADO DEL MAPA Y RUTAS ===
    private void mostrarActividad(Activity act) {
        MapRegion region = act.getSuggestedMap();
        if (region == null) return;

        Image mapImg = new Image(new File(region.getImagePath()).toURI().toString());
        
        mapPane = new Pane();
        mapPane.setPrefSize(mapImg.getWidth(), mapImg.getHeight());
        mapPane.getChildren().add(new ImageView(mapImg));

        projection = new MapProjection(region, mapImg.getWidth(), mapImg.getHeight());

        // Manejador de clics en el mapa
        mapPane.setOnMouseClicked(this::manejarClicEnMapa);

        
        if (btnVelocidad != null && btnVelocidad.isSelected()) {
            dibujarRutaConVelocidad(act, projection);
        } else {
            dibujarRutaNormal(act, projection);
        }
        mostrarAnotacionesGuardadas();

        zoomGroup = new Group(mapPane);
        Group contentGroup = new Group(zoomGroup);
        zoomGroup.setScaleX(zoom_slider.getValue());
        zoomGroup.setScaleY(zoom_slider.getValue());
        
        map_scrollpane.setContent(contentGroup);
    }

    private void manejarClicEnMapa(MouseEvent e) {
        if (projection == null) return;

        if (e.getButton() == MouseButton.SECONDARY) {
            lastClickGeoPoint = projection.unproject(e.getX(), e.getY());
            mapContextMenu.show(mapPane, e.getScreenX(), e.getScreenY());
        } else if (e.getButton() == MouseButton.PRIMARY) {
            mapContextMenu.hide();
            if (estadoActual != EstadoAnotacion.NINGUNO) {
                manejarClicIzquierdoParaFiguras(e);
            }
        }
    }

    private void dibujarRutaNormal(Activity act, MapProjection proj) {
        Polyline route = new Polyline();
        route.setStroke(Color.DODGERBLUE);
        route.setStrokeWidth(3.0);
        
        for (TrackPoint tp : act.getTrackPoints()) {
            Point2D p = proj.project(tp);
            route.getPoints().addAll(p.getX(), p.getY());
        }
        
        Point2D inicio = proj.project(act.getStartPoint());
        Point2D fin = proj.project(act.getEndPoint());
        
        Circle cInicio = new Circle(inicio.getX(), inicio.getY(), 6, Color.GREEN);
        Circle cFin = new Circle(fin.getX(), fin.getY(), 6, Color.RED);
        
        mapPane.getChildren().addAll(route, cInicio, cFin);
    }

    // === ANOTACIONES ===

    private void crearAnotacionPunto() {
        String texto = pedirTexto("Nueva Anotación: Punto");
        if (texto != null && !texto.isEmpty()) {
            Annotation ann = new Annotation(AnnotationType.POINT, texto, "#E74C3C", 2.0, List.of(lastClickGeoPoint));
            guardarYDibujarAnotacion(ann);
        }
    }

    private void crearAnotacionTexto() {
        String texto = pedirTexto("Nueva Anotación: Texto");
        if (texto != null && !texto.isEmpty()) {
            Annotation ann = new Annotation(AnnotationType.TEXT, texto, "#2E4053", 1.0, List.of(lastClickGeoPoint));
            guardarYDibujarAnotacion(ann);
        }
    }

    private void prepararAnotacionLinea() {
        estadoActual = EstadoAnotacion.ESPERANDO_LINEA;
        primerPuntoGeo = lastClickGeoPoint;
        dibujarPuntoTemporal(); 
    }

    private void prepararAnotacionCirculo() {
        estadoActual = EstadoAnotacion.ESPERANDO_CIRCULO;
        primerPuntoGeo = lastClickGeoPoint;
        dibujarPuntoTemporal();
    }
    
    private void dibujarPuntoTemporal() {
        if (projection != null && primerPuntoGeo != null) {
            Point2D pixel = projection.project(primerPuntoGeo);
            puntoTemporal = new Circle(pixel.getX(), pixel.getY(), 4, Color.BLACK);
            mapPane.getChildren().add(puntoTemporal);
        }
    }

    private void manejarClicIzquierdoParaFiguras(MouseEvent event) {
        GeoPoint segundoPuntoGeo = projection.unproject(event.getX(), event.getY());
        String texto = pedirTexto("Configurar Figura");
        if (texto == null) texto = "";

        List<GeoPoint> puntos = List.of(primerPuntoGeo, segundoPuntoGeo);
        Annotation ann = null;

        if (estadoActual == EstadoAnotacion.ESPERANDO_LINEA) {
            ann = new Annotation(AnnotationType.LINE, texto, "#2980B9", 3.0, puntos);
        } else if (estadoActual == EstadoAnotacion.ESPERANDO_CIRCULO) {
            ann = new Annotation(AnnotationType.CIRCLE, texto, "#E74C3C", 2.0, puntos);
        }

        if (ann != null) guardarYDibujarAnotacion(ann);
        
        if (puntoTemporal != null) {
            mapPane.getChildren().remove(puntoTemporal);
            puntoTemporal = null;
        }

        estadoActual = EstadoAnotacion.NINGUNO;
        primerPuntoGeo = null;
    }

    private String pedirTexto(String titulo) {
        TextInputDialog dialog = new TextInputDialog("");
        dialog.setTitle(titulo);
        dialog.setHeaderText("Introduce la descripción:");
        Optional<String> result = dialog.showAndWait();
        return result.orElse(null);
    }

    private void guardarYDibujarAnotacion(Annotation ann) {
        Annotation guardada = app.addAnnotation(currentActivity, ann);
        if (guardada != null) {
            switch (guardada.getType()) {
                case POINT: dibujarPuntoEnMapa(guardada); break;
                case TEXT: dibujarTextoEnMapa(guardada); break;
                case LINE: dibujarLineaEnMapa(guardada); break;
                case CIRCLE: dibujarCirculoEnMapa(guardada); break;
            }
        }
    }

    private void dibujarPuntoEnMapa(Annotation ann) {
        Point2D pixel = projection.project(ann.getGeoPoints().get(0));
        Circle c = new Circle(pixel.getX(), pixel.getY(), 6, Color.web(ann.getColor()));
        mapPane.getChildren().add(c);
        
        if (ann.getText() != null && !ann.getText().isBlank()) {
            javafx.scene.text.Text t = new javafx.scene.text.Text(pixel.getX() + 10, pixel.getY() + 4, ann.getText());
            t.setFill(Color.web(ann.getColor()));
            t.setStyle("-fx-font-weight: bold;");
            mapPane.getChildren().add(t);
        }
    }

    private void dibujarTextoEnMapa(Annotation ann) {
        Point2D pixel = projection.project(ann.getGeoPoints().get(0));
        javafx.scene.text.Text t = new javafx.scene.text.Text(pixel.getX(), pixel.getY(), ann.getText());
        t.setFill(Color.web(ann.getColor()));
        mapPane.getChildren().add(t);
    }

    private void dibujarLineaEnMapa(Annotation ann) {
        Point2D p1 = projection.project(ann.getGeoPoints().get(0));
        Point2D p2 = projection.project(ann.getGeoPoints().get(1));
        Line l = new Line(p1.getX(), p1.getY(), p2.getX(), p2.getY());
        l.setStroke(Color.web(ann.getColor()));
        l.setStrokeWidth(ann.getStrokeWidth());
        mapPane.getChildren().add(l);
        
        if (ann.getText() != null && !ann.getText().isBlank()) {
            double midX = (p1.getX() + p2.getX()) / 2;
            double midY = (p1.getY() + p2.getY()) / 2;
            javafx.scene.text.Text t = new javafx.scene.text.Text(midX, midY - 5, ann.getText());
            t.setFill(Color.web(ann.getColor()));
            t.setStyle("-fx-font-weight: bold;");
            mapPane.getChildren().add(t);
        }
    }

    private void dibujarCirculoEnMapa(Annotation ann) {
        Point2D centro = projection.project(ann.getGeoPoints().get(0));
        Point2D borde = projection.project(ann.getGeoPoints().get(1));
        double radio = centro.distance(borde);
        Circle c = new Circle(centro.getX(), centro.getY(), radio, Color.TRANSPARENT);
        c.setStroke(Color.web(ann.getColor()));
        c.setStrokeWidth(ann.getStrokeWidth());
        mapPane.getChildren().add(c);
        
        if (ann.getText() != null && !ann.getText().isBlank()) {
            javafx.scene.text.Text t = new javafx.scene.text.Text(centro.getX() - 15, centro.getY() - radio - 5, ann.getText());
            t.setFill(Color.web(ann.getColor()));
            t.setStyle("-fx-font-weight: bold;");
            mapPane.getChildren().add(t);
        }
    }

    private void mostrarAnotacionesGuardadas() {
        List<Annotation> lista = currentActivity.getAnnotations();
        if (lista == null) return;
        for (Annotation ann : lista) {
            switch (ann.getType()) {
                case POINT: dibujarPuntoEnMapa(ann); break;
                case TEXT: dibujarTextoEnMapa(ann); break;
                case LINE: dibujarLineaEnMapa(ann); break;
                case CIRCLE: dibujarCirculoEnMapa(ann); break;
            }
        }
    }

    // === ACTUALIZACIÓN DE ESTADÍSTICAS Y GRÁFICAS ===

    private void mostrarEstadisticas(Activity activity) {
        labelDistancia.setText(String.format("Distancia: %.2f km", activity.getTotalDistance() / 1000.0));
        java.time.Duration duracion = activity.getDuration();
        long minutos = duracion.toMinutes();
        long segundos = duracion.getSeconds() % 60;
        labelDuracion.setText(String.format("Duración: %02d:%02d min", minutos, segundos));
        labelVelocidad.setText(String.format("Velocidad media: %.2f km/h", activity.getAverageSpeed()));
        labelRitmo.setText(String.format("Ritmo medio: %.2f min/km", activity.getAveragePace()));  
        labelDesnivelPos.setText(String.format("Desnivel positivo: %.0f m", activity.getElevationGain()));  
        labelDesnivelNeg.setText(String.format("Desnivel negativo: %.0f m", activity.getElevationLoss()));
        labelAltMin.setText(String.format("Altitud mínima: %.0f m", activity.getMinElevation()));
        labelAltMax.setText(String.format("Altitud máxima: %.0f m", activity.getMaxElevation()));
    }

    public void dibujarPerfilDesnivel(Activity activity) {
        if (activity == null) {
            return;
        }

        // 1. Cambiamos el tipo a <String, Number>
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Altitud");

        List<TrackPoint> puntos = activity.getTrackPoints();
        double distanciaAcumuladaKm = 0.0;

        if (!puntos.isEmpty()) {
            TrackPoint anterior = puntos.get(0);
            for (TrackPoint actual : puntos) {
                distanciaAcumuladaKm += GeoUtils.distance(anterior, actual) / 1000.0;

                // 2. Convertimos el número de kilómetros a un texto (ej: "1.25")
                String distanciaTexto = String.format("%.2f", distanciaAcumuladaKm);

                // 3. Añadimos el texto al eje X y la altitud numérica al eje Y
                series.getData().add(new XYChart.Data<>(distanciaTexto, actual.getElevation()));
                anterior = actual;
            }
        }

        graficaDesnivel.getData().clear();
        graficaDesnivel.getData().add(series);
        graficaDesnivel.setCreateSymbols(false); // Ocultar puntos para que vaya más fluido
    }

    // === ZOOM ===
    private void zoom(double scaleValue) {
        if (zoomGroup != null) {
            double scrollH = map_scrollpane.getHvalue();
            double scrollV = map_scrollpane.getVvalue();
            zoomGroup.setScaleX(scaleValue);
            zoomGroup.setScaleY(scaleValue);
            map_scrollpane.setHvalue(scrollH);
            map_scrollpane.setVvalue(scrollV);
        }
    }

    @FXML
    void zoomIn(ActionEvent event) {
        zoom_slider.setValue(zoom_slider.getValue() + 0.1);
    }

    @FXML
    void zoomOut(ActionEvent event) {
        zoom_slider.setValue(zoom_slider.getValue() - 0.1);
    }

    // === NAVEGACIÓN Y MENÚS ===
    @FXML
    private void onEditProfile(ActionEvent event) {
        navegar(event, "/profilefxml/profile.fxml");
    }

    @FXML
    private void onLogout(ActionEvent event) {
        app.logout();
        navegar(event, "/loginfxml/login.fxml");
    }

    @FXML
    private void onShowHistory(ActionEvent event) {
        List<Session> sesiones = app.getSessionsByUser(app.getCurrentUser());
        if (sesiones == null || sesiones.isEmpty()) {
            historial.setText("No hay sesiones registradas.");
            return;
        }

        StringBuilder sb = new StringBuilder("HISTORIAL DE SESIONES\n===================\n");
        for (Session s : sesiones) {
            sb.append("Iniciada: ").append(s.getStartTime().toLocalDate()).append("\n")
                    .append("Duración (s): ").append(s.getDuration().toSeconds()).append("\n")
                    .append("Anotaciones: ").append(s.getAnnotationsCreated()).append("\n\n");
        }
        historial.setText(sb.toString());
    }

    private void navegar(ActionEvent event, String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML private void showPosition(MouseEvent event) {
        if(mapPane != null) {
            mousePosition.setText("X: " + (int) event.getX() + ", Y: " + (int) event.getY());
        }
    }
    
    private void about(ActionEvent event) {
        new Alert(Alert.AlertType.INFORMATION, "Aplicación Running la Safor - IPC 2026").showAndWait();
    }
    
    // === MÉTODOS DEL INTEGRANTE 2: VELOCIDAD ===

    /**
     * Dibuja la ruta aplicando un gradiente de color basado en la velocidad
     * de cada tramo (Escenario 6.2).
     */
    private void dibujarRutaConVelocidad(Activity act, MapProjection proj) {
        List<TrackPoint> puntos = act.getTrackPoints();
        if (puntos.size() < 2) return;
        
        double[] velocidades = new double[puntos.size() - 1];
        double vMin = Double.MAX_VALUE;
        double vMax = Double.MIN_VALUE;
        
        // 1. Calcular las velocidades de cada tramo para encontrar el mínimo y máximo
        for(int i = 0; i < puntos.size() - 1; i++){
            velocidades[i] = puntos.get(i).speedTo(puntos.get(i + 1));
            vMin  = Math.min(vMin, velocidades[i]);
            vMax = Math.max(vMax, velocidades[i]);
        }
        
        // 2. Dibujar cada segmento con su color interpolado
        for(int i = 0; i < puntos.size() - 1; i++){
            Point2D p1 = proj.project(puntos.get(i));
            Point2D p2 = proj.project(puntos.get(i + 1));
            
            // Normalizar la velocidad entre 0.0 y 1.0
            double t = (vMax > vMin) ? (velocidades[i] - vMin) / (vMax - vMin) : 0.5;
            
            Line seg = new Line(p1.getX(), p1.getY(), p2.getX(), p2.getY());
            seg.setStroke(interpolarColor(t));
            seg.setStrokeWidth(3.5);
            mapPane.getChildren().add(seg);
        }
        
        // Añadir marcadores de inicio y fin
        Point2D inicio = proj.project(act.getStartPoint());
        Point2D fin = proj.project(act.getEndPoint());
        Circle cInicio = new Circle(inicio.getX(), inicio.getY(), 6, Color.GREEN);
        Circle cFin = new Circle(fin.getX(), fin.getY(), 6, Color.RED);
        mapPane.getChildren().addAll(cInicio, cFin);
    }
    
    /**
     * Interpola colores de Azul (lento) a Verde (medio) a Rojo (rápido).
     */
    private Color interpolarColor(double t) {
        if(t < 0.5) return Color.BLUE.interpolate(Color.LIME, t * 2);
        else return Color.LIME.interpolate(Color.RED, (t - 0.5) * 2); 
    }
    
    
}
