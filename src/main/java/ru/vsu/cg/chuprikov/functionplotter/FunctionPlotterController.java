package ru.vsu.cg.chuprikov.functionplotter;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import ru.vsu.cg.chuprikov.functionplotter.rasterization.Rasterization;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class FunctionPlotterController {

    @FXML private Canvas canvas;
    @FXML private TextField formulaField;
    @FXML private Label errorLabel;
    @FXML private VBox parametersBox;

    private final Map<String, Double> parameters =
            new LinkedHashMap<>();

    private ExpressionParser.DoubleUnaryOperator function;

    private double scale = 50;
    private double centerX = 400;
    private double centerY = 300;

    private double dragX;
    private double dragY;

    @FXML
    private void initialize() {

        canvas.widthProperty().addListener((o, oldValue, newValue) -> {
            centerX += (newValue.doubleValue()
                    - oldValue.doubleValue()) / 2;
            draw();
        });

        canvas.heightProperty().addListener((o, oldValue, newValue) -> {
            centerY += (newValue.doubleValue()
                    - oldValue.doubleValue()) / 2;
            draw();
        });

        canvas.setOnScroll(event -> {
            double oldScale = scale;

            double factor =
                    event.getDeltaY() > 0 ? 1.15 : 1 / 1.15;

            scale = Math.max(2, Math.min(5000, scale * factor));

            double ratio = scale / oldScale;

            centerX = event.getX()
                    - (event.getX() - centerX) * ratio;

            centerY = event.getY()
                    - (event.getY() - centerY) * ratio;

            draw();
        });

        canvas.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                dragX = event.getX();
                dragY = event.getY();
            }
        });

        canvas.setOnMouseDragged(event -> {
            if (!event.isPrimaryButtonDown()) {
                return;
            }

            centerX += event.getX() - dragX;
            centerY += event.getY() - dragY;

            dragX = event.getX();
            dragY = event.getY();

            draw();
        });

        formulaField.setOnAction(event -> build());

        build();
    }

    @FXML
    private void build() {
        Map<String, Double> previousParameters =
                new LinkedHashMap<>(parameters);

        parameters.clear();

        try {
            function = ExpressionParser.parse(
                    formulaField.getText(), parameters);

            parameters.replaceAll((name, value) ->
                    previousParameters.getOrDefault(name, value));

            errorLabel.setText("");

            createSliders();

        } catch (IllegalArgumentException e) {
            function = null;
            parameters.clear();
            parametersBox.getChildren().clear();

            errorLabel.setText("Ошибка: " + e.getMessage());
        }

        draw();
    }

    private void createSliders() {
        parametersBox.getChildren().clear();

        for (String name : parameters.keySet()) {

            Label nameLabel = new Label(name + " =");
            nameLabel.setMinWidth(35);

            Slider slider = new Slider(
                    -10, 10, parameters.get(name));

            slider.setPrefWidth(240);
            slider.setShowTickMarks(true);
            slider.setShowTickLabels(true);
            slider.setMajorTickUnit(5);
            slider.setBlockIncrement(0.1);

            Label valueLabel = new Label(
                    String.format(Locale.US, "%.2f",
                            parameters.get(name)));

            valueLabel.setMinWidth(60);

            slider.valueProperty().addListener((o, oldValue, newValue) -> {
                double value = newValue.doubleValue();

                parameters.put(name, value);

                valueLabel.setText(
                        String.format(Locale.US, "%.2f", value));

                draw();
            });

            HBox row = new HBox(
                    10, nameLabel, slider, valueLabel);

            row.setAlignment(Pos.CENTER_LEFT);

            parametersBox.getChildren().add(row);
        }
    }

    @FXML
    private void reset() {
        scale = 50;

        centerX = canvas.getWidth() / 2;
        centerY = canvas.getHeight() / 2;

        parameters.clear();

        formulaField.setText("sin(x)");

        build();
    }

    private double gridStep() {
        double target = 80 / scale;

        double magnitude =
                Math.pow(10, Math.floor(Math.log10(target)));

        double normalized = target / magnitude;

        if (normalized < 2) {
            return magnitude;
        }

        if (normalized < 5) {
            return 2 * magnitude;
        }

        return 5 * magnitude;
    }

    private String formatNumber(double value) {
        if (Math.abs(value) < 1e-10) {
            return "0";
        }

        return String.format(Locale.US, "%.4g", value);
    }

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();

        double w = canvas.getWidth();
        double h = canvas.getHeight();

        if (w <= 0 || h <= 0) {
            return;
        }

        g.setFill(Color.WHITE);
        g.fillRect(0, 0, w, h);

        drawGrid(g, w, h);
        drawFunction(g, w, h);
    }

    private void drawGrid(GraphicsContext g, double w, double h) {

        double mathStep = gridStep();
        double step = mathStep * scale;

        double startX = centerX
                - Math.ceil(centerX / step) * step;

        double startY = centerY
                - Math.ceil(centerY / step) * step;

        g.setStroke(Color.LIGHTGRAY);
        g.setLineWidth(1);

        for (double x = startX; x < w; x += step) {
            g.strokeLine(x, 0, x, h);
        }

        for (double y = startY; y < h; y += step) {
            g.strokeLine(0, y, w, y);
        }

        g.setStroke(Color.BLACK);
        g.setLineWidth(1.5);

        g.strokeLine(0, centerY, w, centerY);
        g.strokeLine(centerX, 0, centerX, h);

        g.setFill(Color.BLACK);

        double labelY = Math.max(
                15, Math.min(h - 5, centerY + 15));

        double labelX = Math.max(
                4, Math.min(w - 45, centerX + 5));

        for (double x = startX; x < w; x += step) {
            double value = (x - centerX) / scale;

            g.fillText(formatNumber(value), x + 3, labelY);
        }

        for (double y = startY; y < h; y += step) {
            double value = (centerY - y) / scale;

            if (Math.abs(value) > 1e-10) {
                g.fillText(formatNumber(value), labelX, y - 3);
            }
        }
    }

    private void drawFunction(
            GraphicsContext g, double w, double h) {

        if (function == null) {
            return;
        }

        double oldY = Double.NaN;

        for (int px = 0; px < w; px++) {

            double x = (px - centerX) / scale;
            double py = centerY - function.apply(x) * scale;

            if (Double.isFinite(oldY)
                    && Double.isFinite(py)
                    && Math.abs(oldY) < h * 10
                    && Math.abs(py) < h * 10
                    && Math.abs(py - oldY) < h) {

                boolean continuous = true;

                for (int i = 1; i < 4; i++) {

                    double t = i / 4.0;

                    double sampleX =
                            (px - 1 + t - centerX) / scale;

                    double sampleY = centerY
                            - function.apply(sampleX) * scale;

                    double expectedY =
                            oldY + (py - oldY) * t;

                    double tolerance = Math.max(
                            3, Math.abs(py - oldY) * 0.25);

                    if (!Double.isFinite(sampleY)
                            || Math.abs(sampleY - expectedY)
                            > tolerance) {

                        continuous = false;
                        break;
                    }
                }

                if (continuous) {
                    Rasterization.drawLine(
                            px - 1,
                            (int) Math.round(oldY),
                            px,
                            (int) Math.round(py),
                            (pixelX, pixelY) -> {
                                if (pixelX >= 0 && pixelX < w
                                        && pixelY >= 0 && pixelY < h) {

                                    g.getPixelWriter().setColor(
                                            pixelX, pixelY, Color.BLUE);
                                }
                            }
                    );
                }
            }

            oldY = py;
        }
    }
}
