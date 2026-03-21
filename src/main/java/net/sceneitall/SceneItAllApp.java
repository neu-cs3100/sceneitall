package net.sceneitall;

import net.sceneitall.config.AdapterType;
import net.sceneitall.config.AppConfig;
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
                getClass().getResource("/net/sceneitall/ui/view/MainView.fxml"));
        javafx.scene.Parent root = loader.load();

        Scene scene = new Scene(root, 1200, 800);

        // Load CSS theme
        String theme = System.getProperty("sceneitall.theme", "light");
        String themeCSS = "/net/sceneitall/css/%s-theme.css".formatted(theme);
        var themeResource = getClass().getResource(themeCSS);
        if (themeResource != null) {
            scene.getStylesheets().add(themeResource.toExternalForm());
        }
        var sharedCSS = getClass().getResource("/net/sceneitall/css/shared.css");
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
