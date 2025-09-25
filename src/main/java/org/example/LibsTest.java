package org.example;

// JavaFX imports
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

// Jadex imports
import jadex.base.Starter;
import jadex.bridge.IExternalAccess;
import jadex.bridge.service.search.ServiceQuery;

public class LibsTest extends Application {

    public static void main(String[] args) {
        System.out.println("=== Testing Library Imports ===");

        // Test Jadex imports
        testJadexImports();

        // Test JavaFX imports
        testJavaFXImports();

        // Launch JavaFX application
        System.out.println("Launching JavaFX GUI...");
        launch(args);
    }

    private static void testJadexImports() {
        System.out.println("\n--- Testing Jadex Imports ---");
        try {
            // Test basic Jadex classes
            System.out.println("✓ Jadex Starter class: " + Starter.class.getName());
            System.out.println("✓ Jadex IExternalAccess interface: " + IExternalAccess.class.getName());
            System.out.println("✓ Jadex ServiceQuery class: " + ServiceQuery.class.getName());

            System.out.println("✓ Jadex classes loaded successfully!");

        } catch (Exception e) {
            System.err.println("✗ Error testing Jadex imports: " + e.getMessage());
        }
    }

    private static void testJavaFXImports() {
        System.out.println("\n--- Testing JavaFX Imports ---");
        try {
            // Test basic JavaFX classes
            System.out.println("✓ JavaFX Application class: " + Application.class.getName());
            System.out.println("✓ JavaFX Stage class: " + Stage.class.getName());
            System.out.println("✓ JavaFX Scene class: " + Scene.class.getName());
            System.out.println("✓ JavaFX Button class: " + Button.class.getName());
            System.out.println("✓ JavaFX Label class: " + Label.class.getName());
            System.out.println("✓ JavaFX VBox class: " + VBox.class.getName());

            System.out.println("✓ JavaFX classes loaded successfully!");

        } catch (Exception e) {
            System.err.println("✗ Error testing JavaFX imports: " + e.getMessage());
        }
    }

    @Override
    public void start(Stage primaryStage) {
        System.out.println("\n--- Starting JavaFX Application ---");

        // Create UI components
        Label titleLabel = new Label("Library Import Test");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        Label jadexLabel = new Label("✓ Jadex libraries imported successfully");
        jadexLabel.setStyle("-fx-text-fill: green;");

        Label javafxLabel = new Label("✓ JavaFX libraries imported successfully");
        javafxLabel.setStyle("-fx-text-fill: green;");

        Button testButton = new Button("Test Button (JavaFX working!)");
        testButton.setOnAction(e -> {
            System.out.println("Button clicked! JavaFX event handling works!");
            jadexLabel.setText("✓ Jadex + Button interaction working!");
        });

        Button closeButton = new Button("Close Application");
        closeButton.setOnAction(e -> {
            System.out.println("Closing application...");
            primaryStage.close();
        });

        // Create layout
        VBox root = new VBox(10);
        root.setStyle("-fx-padding: 20; -fx-alignment: center;");
        root.getChildren().addAll(titleLabel, jadexLabel, javafxLabel, testButton, closeButton);

        // Create scene and show stage
        Scene scene = new Scene(root, 400, 250);
        primaryStage.setTitle("Jadex & JavaFX Libraries Test");
        primaryStage.setScene(scene);
        primaryStage.show();

        System.out.println("✓ JavaFX GUI launched successfully!");
    }
}
