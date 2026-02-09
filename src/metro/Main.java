import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main extends Application {
    private static final String STATIONS_FILE = "stations.json";

    // Классы зачастую в отдельных файлах
    static class Station {
        // область видимости (public/private) пишется всегда
        String name;
        double lat;
        double lon;
        String color;

        public Station(String name, double lat, double lon, String color) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
            this.color = color;
        }
    }

    private List<Station> loadStations(String filename) throws IOException {
        String jsonText = new String(Files.readAllBytes(Paths.get(filename)));

        JSONArray arr = new JSONArray(jsonText);

        List<Station> stations = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.getJSONObject(i);
            stations.add(new Station(
                    obj.getString("name"),
                    obj.getDouble("lat"),
                    obj.getDouble("lon"),
                    obj.getString("color")
            ));
        }
        return stations;
    }

    /**
     * Документацию пишем так (именно перед полями и методами, а не внутри)
     */
    private double scaleLat(double lat, double minLat, double maxLat, double canvasHeight) {
        // Нормализация и инверсия координат (север сверху)
        /**
         * Вот так не делают
         */
        return canvasHeight - ((lat - minLat) / (maxLat - minLat) * canvasHeight);
    }

    private double scaleLon(double lon, double minLon, double maxLon, double canvasWidth) {
        // Нормализация координат
        return ((lon - minLon) / (maxLon - minLon)) * canvasWidth;
    }

    private Color parseColor(String colorName) {
        /*
        return switch (colorName.toUpperCase()) {
            case "RED" -> Color.RED;
            case "BLUE" -> Color.BLUE;
            case "GREEN" -> Color.GREEN;
            case "ORANGE" -> Color.ORANGE;
            case "PURPLE" -> Color.PURPLE;
            default -> Color.BLACK; // цвет по умолчанию, если цвет неизвестен
        };
         */
        switch (colorName.toUpperCase()) {
            case "RED":
                return Color.RED;
            case "BLUE":
                return Color.BLUE;
            case "GREEN":
                return Color.GREEN;
            case "ORANGE":
                return Color.ORANGE;
            case "PURPLE":
                return Color.PURPLE;
            default:
                return Color.BLACK; // цвет по умолчанию, если цвет неизвестен
        }
    }

    @Override
    public void start(Stage stage) throws IOException {
        Pane root = new Pane();
        double canvasWidth = 800;
        double canvasHeight = 600;

        // Загружаем станции из JSON
        List<Station> stations = loadStations(STATIONS_FILE);

        if (stations.isEmpty()) {
            System.out.println("Нет станций для отображения!");
            return;
        }

        // Находим границы координат для масштабирования
        double minLat = stations.get(0).lat;
        double maxLat = stations.get(0).lat;
        double minLon = stations.get(0).lon;
        double maxLon = stations.get(0).lon;

        for (Station st : stations) {
            minLat = Math.min(minLat, st.lat);
            maxLat = Math.max(maxLat, st.lat);
            minLon = Math.min(minLon, st.lon);
            maxLon = Math.max(maxLon, st.lon);
        }

        // Добавляем отступы по краям
        minLat -= (maxLat - minLat) * 0.1;
        maxLat += (maxLat - minLat) * 0.1;
        minLon -= (maxLon - minLon) * 0.1;
        maxLon += (maxLon - minLon) * 0.1;

        // Группируем станции по цветам
        Map<String, List<Station>> stationsByColor = new HashMap<>();
        for (Station st : stations) {
            stationsByColor.putIfAbsent(st.color, new ArrayList<>());
            stationsByColor.get(st.color).add(st);
        }

        // Создаем круги и соединяем линии одного цвета
        Map<String, List<Circle>> circlesByColor = new HashMap<>();

        for (Station st : stations) {
            double x = scaleLon(st.lon, minLon, maxLon, canvasWidth);
            double y = scaleLat(st.lat, minLat, maxLat, canvasHeight);

            Color stationColor = parseColor(st.color);
            Circle c = new Circle(x, y, 5, stationColor);

            // Добавляем тонкую белую обводку
            c.setStroke(Color.WHITE);
            c.setStrokeWidth(1);

            root.getChildren().add(c);

            // Добавляем подпись станции
            Text label = new Text(x + 8, y - 8, st.name);
            label.setFont(Font.font("Arial", 10));
            label.setFill(Color.BLACK);
            root.getChildren().add(label);

            // Сохраняем круги по цветам для последующего соединения
            circlesByColor.putIfAbsent(st.color, new ArrayList<>());
            circlesByColor.get(st.color).add(c);

            System.out.println("Добавлена станция: " + st.name + " (" + st.color + ") at (" + x + ", " + y + ")");
        }

        // Соединяем станции одного цвета линиями
        for (Map.Entry<String, List<Circle>> entry : circlesByColor.entrySet()) {
            List<Circle> circles = entry.getValue();
            Color lineColor = parseColor(entry.getKey());

            // Соединяем последовательно все станции одного цвета
            for (int i = 0; i < circles.size() - 1; i++) {
                Circle a = circles.get(i);
                Circle b = circles.get(i + 1);

                Line line = new Line(a.getCenterX(), a.getCenterY(), b.getCenterX(), b.getCenterY());
                line.setStrokeWidth(2);
                line.setStroke(lineColor);
                root.getChildren().add(line);
            }

            System.out.println("Соединено " + (circles.size() - 1) + " линий для цвета: " + entry.getKey());
        }

        System.out.println("Всего станций: " + stations.size());

        Scene scene = new Scene(root, canvasWidth, canvasHeight, Color.LIGHTGRAY);
        stage.setTitle("Metro2D Map - " + stations.size() + " stations");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}