module ru.vsu.cg.chuprikov.functionplotter {
    requires javafx.controls;
    requires javafx.fxml;


    opens ru.vsu.cg.chuprikov.functionplotter to javafx.fxml;
    exports ru.vsu.cg.chuprikov.functionplotter;
}