package edu.northeastern.cs3100.sceneitall;

import edu.northeastern.cs3100.sceneitall.config.AdapterType;
import edu.northeastern.cs3100.sceneitall.config.AppConfig;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX Application entry point for SceneItAll.
 */
public class SceneItAllApp extends Application {

    private static AppConfig appConfig;

    @Override
    public void init() {
        // Read adapter type from system property, default to IN_MEMORY
        String adapterProp = System.getProperty("sceneitall.adapter", "IN_MEMORY");
        AdapterType adapterType = AdapterType.valueOf(adapterProp);
        appConfig = new AppConfig(adapterType);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/edu/northeastern/cs3100/sceneitall/ui/view/MainView.fxml"));
        javafx.scene.Parent root = loader.load();

        Scene scene = new Scene(root, 1200, 800);

        // Load CSS theme
        String theme = System.getProperty("sceneitall.theme", "light");
        String themeCSS = "/edu/northeastern/cs3100/sceneitall/css/%s-theme.css".formatted(theme);
        var themeResource = getClass().getResource(themeCSS);
        if (themeResource != null) {
            scene.getStylesheets().add(themeResource.toExternalForm());
        }
        var sharedCSS = getClass().getResource("/edu/northeastern/cs3100/sceneitall/css/shared.css");
        if (sharedCSS != null) {
            scene.getStylesheets().add(sharedCSS.toExternalForm());
        }

        primaryStage.setTitle("SceneItAll — Smart Home Control");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static AppConfig getAppConfig() {
        return appConfig;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
