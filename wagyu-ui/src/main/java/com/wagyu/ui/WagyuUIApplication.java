package com.wagyu.ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class WagyuUIApplication extends Application {

    private static WagyuSpringApp springApp;

    public static void main(String[] args) {
        springApp = WagyuSpringApp.run(args);
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainView.fxml"));
        loader.setControllerFactory(springApp.getApplicationContext()::getBean);
        Parent root = loader.load();

        Scene scene = new Scene(root, 1400, 860);
        scene.getStylesheets().add(getClass().getResource("/css/light.css").toExternalForm());

        primaryStage.setTitle("⚡ Wagyu Suite — Proxy & Repeater");
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (springApp != null) springApp.close();
    }
}
