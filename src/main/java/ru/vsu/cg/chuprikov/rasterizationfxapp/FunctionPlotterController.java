package ru.vsu.cg.chuprikov.rasterizationfxapp;

import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.AnchorPane;
import javafx.scene.paint.Color;

public class FunctionPlotterController {
    @FXML private AnchorPane anchorPane;
    @FXML private Canvas canvas;
    @FXML private TextField formulaField;
    @FXML private Label errorLabel;
    private ExpressionParser.DoubleUnaryOperator function;
    private double scale = 50, centerX = 400, centerY = 300, dragX, dragY;

    @FXML private void initialize() {
        anchorPane.widthProperty().addListener((o,a,b) -> { canvas.setWidth(b.doubleValue()); draw(); });
        anchorPane.heightProperty().addListener((o,a,b) -> { canvas.setHeight(b.doubleValue() - 40); draw(); });
        canvas.setOnScroll(e -> { scale *= e.getDeltaY() > 0 ? 1.15 : 1 / 1.15; scale = Math.max(5, Math.min(500, scale)); draw(); });
        canvas.setOnMousePressed(e -> { if (e.getButton() == MouseButton.PRIMARY) { dragX=e.getX(); dragY=e.getY(); } });
        canvas.setOnMouseDragged(e -> { centerX += e.getX()-dragX; centerY += e.getY()-dragY; dragX=e.getX(); dragY=e.getY(); draw(); });
        formulaField.setOnAction(e -> build()); build();
    }

    @FXML private void build() {
        try { function=ExpressionParser.parse(formulaField.getText()); errorLabel.setText(""); }
        catch (IllegalArgumentException e) { function=null; errorLabel.setText("Ошибка: "+e.getMessage()); }
        draw();
    }

    @FXML private void reset() { scale=50; centerX=canvas.getWidth()/2; centerY=canvas.getHeight()/2; formulaField.setText("sin(x)"); build(); }

    private void draw() {
        GraphicsContext g=canvas.getGraphicsContext2D(); double w=canvas.getWidth(), h=canvas.getHeight();
        g.setFill(Color.WHITE); g.fillRect(0,0,w,h); double step=scale>=25?scale:scale*5;
        g.setStroke(Color.LIGHTGRAY); g.setLineWidth(1);
        for(double x=centerX%step;x<w;x+=step) g.strokeLine(x,0,x,h);
        for(double y=centerY%step;y<h;y+=step) g.strokeLine(0,y,w,y);
        g.setStroke(Color.BLACK); g.setLineWidth(1.5); g.strokeLine(0,centerY,w,centerY); g.strokeLine(centerX,0,centerX,h);
        g.setFill(Color.BLACK); g.setLineWidth(1);
        for(double x=centerX%step;x<w;x+=step) if(x+3<w) g.fillText(String.format("%.2g",(x-centerX)/scale),x+3,centerY+15);
        for(double y=centerY%step;y<h;y+=step) if(y>12) g.fillText(String.format("%.2g",(centerY-y)/scale),centerX+4,y-3);
        if(function==null)return; g.setStroke(Color.BLUE); g.setLineWidth(2); boolean connected=false; double oldY=0;
        for(int px=0;px<w;px++){ double value; try{value=function.apply((px-centerX)/scale);}catch(RuntimeException e){connected=false;continue;} double py=centerY-value*scale; boolean valid=Double.isFinite(py)&&Math.abs(py)<h*10; if(valid&&connected&&Math.abs(py-oldY)<h)g.strokeLine(px-1,oldY,px,py); connected=valid; oldY=py; }
    }
}
