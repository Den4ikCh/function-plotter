module ru.vsu.cg.chuprikov.rasterizationfxapp {
    requires javafx.controls;
    requires javafx.fxml;


    opens ru.vsu.cg.chuprikov.rasterizationfxapp to javafx.fxml;
    exports ru.vsu.cg.chuprikov.rasterizationfxapp;
}