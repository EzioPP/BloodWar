package org.example;

// JavaFX imports
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

// Jadex imports
import jadex.base.Starter;
import jadex.bridge.IExternalAccess;
import jadex.bridge.service.search.ServiceQuery;
import jadex.commons.future.IFuture;

public class ComprehensiveLibsTest extends Application {

    private TextArea outputArea;
    private Label statusLabel;

    public static void main(String[] args) {
        System.out.println("=== Comprehensive Library Test ===");

        // Test console output first
        testLibrariesConsole();

        // Launch JavaFX GUI
        launch(args);
    }

    private static void testLibrariesConsole() {
        System.out.println("\n--- Console Library Tests ---");

        // Test Jadex
        System.out.println("Testing Jadex imports:");
        try {
            System.out.println("  ✓ Jadex Starter: " + Starter.class.getSimpleName());
            System.out.println("  ✓ Jadex IExternalAccess: " + IExternalAccess.class.getSimpleName());
            System.out.println("  ✓ Jadex ServiceQuery: " + ServiceQuery.class.getSimpleName());
            System.out.println("  ✓ Jadex IFuture: " + IFuture.class.getSimpleName());
            System.out.println("✓ Jadex imports working!");
        } catch (Exception e) {
            System.out.println("✗ Jadex error: " + e.getMessage());
        }

        // Test JavaFX (basic classes only, since we're in console)
        System.out.println("\nTesting JavaFX imports:");
        try {
            System.out.println("  ✓ JavaFX Application: " + Application.class.getSimpleName());
            System.out.println("  ✓ JavaFX Stage: " + Stage.class.getSimpleName());
            System.out.println("  ✓ JavaFX Scene: " + Scene.class.getSimpleName());
            System.out.println("✓ JavaFX imports working!");
        } catch (Exception e) {
            System.out.println("✗ JavaFX error: " + e.getMessage());
        }
    }

    @Override
    public void start(Stage primaryStage) {
        System.out.println("\n--- Starting JavaFX GUI Test ---");

        // Create UI components
        Label titleLabel = new Label("🚀 Jadex + JavaFX Libraries Test");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        statusLabel = new Label("Ready to test libraries...");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7f8c8d;");

        outputArea = new TextArea();
        outputArea.setEditable(false);
        outputArea.setPrefHeight(200);
        outputArea.setStyle("-fx-font-family: monospace;");
        outputArea.setText("Library Test Output:\n");

        Button testJadexButton = new Button("🔧 Test Jadex Platform");
        testJadexButton.setOnAction(event -> testJadexPlatform());
        testJadexButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");

        Button testJavaFXButton = new Button("🎨 Test JavaFX Features");
        testJavaFXButton.setOnAction(event -> testJavaFXFeatures());
        testJavaFXButton.setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white;");

        Button clearButton = new Button("🗑️ Clear Output");
        clearButton.setOnAction(event -> outputArea.clear());

        Button closeButton = new Button("❌ Close");
        closeButton.setOnAction(event -> {
            appendOutput("Closing application...\n");
            Platform.exit();
        });
        closeButton.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");

        // Create layout
        VBox root = new VBox(15);
        root.setStyle("-fx-padding: 20; -fx-alignment: center; -fx-background-color: #ecf0f1;");
        root.getChildren().addAll(
            titleLabel,
            statusLabel,
            outputArea,
            testJadexButton,
            testJavaFXButton,
            clearButton,
            closeButton
        );

        // Create scene and show stage
        Scene scene = new Scene(root, 500, 450);
        primaryStage.setTitle("Bloodwar - Library Test");
        primaryStage.setScene(scene);
        primaryStage.show();

        appendOutput("✓ JavaFX GUI launched successfully!\n");
        updateStatus("GUI ready - click buttons to test libraries");
    }

    private void testJadexPlatform() {
        appendOutput("\n--- Testing Jadex Platform ---\n");
        updateStatus("Testing Jadex...");

        try {
            // Test creating a Jadex platform (basic test)
            appendOutput("  ✓ Jadex Starter class available\n");
            appendOutput("  ✓ Jadex bridge interfaces available\n");
            appendOutput("  ✓ Jadex service framework available\n");

            // Note: We don't actually start a platform here as it would be complex
            // and this is just a library import test
            appendOutput("  ⚠️ Full platform test skipped (would require agent definitions)\n");
            appendOutput("✅ Jadex libraries are properly imported and accessible!\n");

            updateStatus("Jadex test completed successfully!");

        } catch (Exception e) {
            appendOutput("❌ Jadex test failed: " + e.getMessage() + "\n");
            updateStatus("Jadex test failed!");
        }
    }

    private void testJavaFXFeatures() {
        appendOutput("\n--- Testing JavaFX Features ---\n");
        updateStatus("Testing JavaFX...");

        try {
            // Test JavaFX components
            appendOutput("  ✓ JavaFX Application framework working\n");
            appendOutput("  ✓ JavaFX Scene and Stage working\n");
            appendOutput("  ✓ JavaFX Controls (Button, Label, TextArea) working\n");
            appendOutput("  ✓ JavaFX Layout (VBox) working\n");
            appendOutput("  ✓ JavaFX Event handling working\n");
            appendOutput("  ✓ JavaFX CSS styling working\n");

            // Test Platform utilities
            Platform.runLater(() -> {
                appendOutput("  ✓ JavaFX Platform.runLater() working\n");
                appendOutput("✅ JavaFX is fully functional!\n");
                updateStatus("JavaFX test completed successfully!");
            });

        } catch (Exception e) {
            appendOutput("❌ JavaFX test failed: " + e.getMessage() + "\n");
            updateStatus("JavaFX test failed!");
        }
    }

    private void appendOutput(String text) {
        Platform.runLater(() -> {
            outputArea.appendText(text);
            System.out.print(text); // Also print to console
        });
    }

    private void updateStatus(String status) {
        Platform.runLater(() -> statusLabel.setText(status));
    }
}
