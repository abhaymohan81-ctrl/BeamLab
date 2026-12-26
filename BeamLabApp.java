import java.net.URL;
import java.util.ArrayList;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.text.TextAlignment;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * JavaFX interface for BeamLab, a two-dimensional structural analysis tool.
 * Allows users to configure a simply supported beam, add or remove loads,
 * inspect support reactions and maximum internal forces, and visualize loads.
 *
 * <p>The interface displays forces in kN and moments in kN·m, while the
 * engineering model and solver use N and N·m. All distances are in meters.
 * Force angles are measured counterclockwise from the positive x-axis.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public class BeamLabApp extends Application {

    // Unit conversion and display-only rounding.
    private static final double NEWTONS_PER_KILONEWTON = 1000.0;
    private static final double DISPLAY_ZERO_TOLERANCE = 0.005;

    // Shared drawing dimensions (pixels) and load colors.
    private static final double BEAM_PADDING = 50;
    private static final double DIAGRAM_VERTICAL_PADDING = 45.0;
    private static final double ARROW_LENGTH = 30;
    private static final double ARROW_HEAD_SIZE = 7;
    private static final double LABEL_OFFSET = 15;
    private static final Color BEAM_COLOR = Color.WHITE;
    private static final double DIAGRAM_ZERO_TOLERANCE = 1e-9;
    private static final Color AXIAL_DIAGRAM_COLOR =
            Color.web("#4ADE80");
    private static final Color TRACKING_LINE_COLOR =
            Color.WHITE;

    private static final Color SHEAR_DIAGRAM_COLOR =
            Color.web("#2DD4BF");

    private static final Color BENDING_DIAGRAM_COLOR =
            Color.web("#60A5FA");

    private static final Color AXIS_COLOR =
            Color.web("#8CA598");

    private static final Color POINT_LOAD_COLOR =
            Color.web("#FF7777");

    private static final Color MOMENT_LOAD_COLOR =
            Color.web("#60A5FA");

    private static final Color DISTRIBUTED_LOAD_COLOR =
            Color.web("#2DD4BF");

    // Current engineering model; null until the user creates a beam.
    private Beam beam;

    // Beam configuration and reaction results.
    private Label beamLengthResult;
    private Label axResult;
    private Label ayResult;
    private Label byResult;

    // Maximum internal forces.
    private Label maxAxialResult;
    private Label maxShearResult;
    private Label maxBendingResult;

    // Structural checks.
    private Label equilibriumResult;
    private Label upliftResult;

    // Transparent overlays for interactive section inspection.
    private Canvas axialTrackingCanvas;
    private Canvas shearTrackingCanvas;
    private Canvas bendingTrackingCanvas;

    // Displays engineering values at the inspected section.
    private Label sectionResult;

    // Applied loads.
    private ListView<String> appliedLoadsList;

    // Canvas for beam visualization.
    private Canvas beamCanvas;
    // Canvases for internal force and moment diagrams.
    private Canvas axialCanvas;
    private Canvas shearCanvas;
    private Canvas bendingCanvas;

    /**
     * Builds the application window, initializes all controls and registers
     * the event handlers that connect the interface to the beam model.
     *
     * @param primaryStage the main JavaFX window
     */
    @Override
    public void start(Stage primaryStage) {
        BorderPane root = new BorderPane();
        beamCanvas = new Canvas(700, 200);

        axialCanvas = new Canvas(700, 180);
        shearCanvas = new Canvas(700, 180);
        bendingCanvas = new Canvas(700, 180);
        axialTrackingCanvas = new Canvas(
                axialCanvas.getWidth(),
                axialCanvas.getHeight());

        shearTrackingCanvas = new Canvas(
                shearCanvas.getWidth(),
                shearCanvas.getHeight());

        bendingTrackingCanvas = new Canvas(
                bendingCanvas.getWidth(),
                bendingCanvas.getHeight());
        // Stage 1: Create the header.
        HBox header = new HBox(15);

        Label title = new Label("BeamLab");
        Label subtitle = new Label("Structural Analysis");

        header.getChildren().addAll(title, subtitle);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(15));

        // Stage 2: Create the sidebar.
        VBox sidebar = new VBox(10);

        Label beamConfiguration = new Label("Beam Configuration");
        Label beamLengthLabel = new Label("Beam Length (m):");

        TextField lengthInput = new TextField();
        lengthInput.setPromptText("Enter beam length (m)");

        Button createBeamButton = new Button("Create Beam");

        // Load type selection.
        Label loadInput = new Label("Add Load");

        ComboBox<String> loadTypeInput = new ComboBox<>();

        loadTypeInput.getItems().addAll(
                "Point Load",
                "Applied Moment",
                "Uniform Distributed Load");

        loadTypeInput.setValue("Point Load");
        loadTypeInput.setMaxWidth(Double.MAX_VALUE);

        // Point load magnitude.
        Label magnitudeLabel = new Label("Magnitude (kN):");

        TextField magnitudeInput = new TextField();
        magnitudeInput.setPromptText("Enter load magnitude");

        // Shared position input.
        Label positionLabel = new Label("Position (m):");

        TextField positionInput = new TextField();
        positionInput.setPromptText("Distance, start, middle or end");

        // Shared angle input.
        Label angleLabel = new Label("Angle (degrees):");

        TextField angleInput = new TextField();
        angleInput.setPromptText("Degrees or up/down/left/right");
        angleInput.setText("0");

        // Applied moment input.
        Label momentLabel = new Label("Moment (kN·m):");

        TextField momentInput = new TextField();
        momentInput.setPromptText("Enter signed moment");

        // Distributed load inputs.
        Label intensityLabel = new Label("Intensity (kN/m):");

        TextField intensityInput = new TextField();
        intensityInput.setPromptText("Enter load intensity");

        Label startLabel = new Label("Start Position (m):");

        TextField startInput = new TextField();
        startInput.setPromptText("Distance or start");

        Label endLabel = new Label("End Position (m):");

        TextField endInput = new TextField();
        endInput.setPromptText("Distance or end");

        // Dynamic load input container.
        VBox loadFields = new VBox(10);

        loadFields.getChildren().addAll(
                magnitudeLabel,
                magnitudeInput,
                positionLabel,
                positionInput,
                angleLabel,
                angleInput);

        // Load management buttons.
        Button addLoadButton = new Button("Add Load");

        Button removeLoadButton = new Button("Remove Selected Load");
        removeLoadButton.setMaxWidth(Double.MAX_VALUE);
        removeLoadButton.setDisable(true);

        // Applied loads list.
        Label appliedLoads = new Label("Applied Loads");

        this.appliedLoadsList = new ListView<>();
        this.appliedLoadsList.setPrefHeight(150);
        this.appliedLoadsList.setPlaceholder(
                new Label("No loads applied"));

        // Assemble the sidebar.
        sidebar.getChildren().addAll(
                beamConfiguration,
                beamLengthLabel,
                lengthInput,
                createBeamButton,
                loadInput,
                loadTypeInput,
                loadFields,
                addLoadButton,
                appliedLoads,
                this.appliedLoadsList,
                removeLoadButton);

        sidebar.setPadding(new Insets(15));
        sidebar.setPrefWidth(280);

        // Stage 3: Create the results area.
        VBox results = new VBox(15);

        Label visualization = new Label("Beam Visualization");
        Label reactions = new Label("Support Reactions");
        // Diagram headings, sign conventions, plots and numerical maxima.
        Label axial = new Label("Axial Force Diagram (kN)");
        Label axialNote = new Label(
                "Positive: Tension | Negative: Compression");

        Label shear = new Label("Shear Force Diagram (kN)");
        Label shearNote = new Label(
                "Positive shear acts downward on the left section's cut face.");

        Label bending = new Label("Bending Moment Diagram (kN·m)");
        Label bendingNote = new Label(
                "Positive: Sagging | Negative: Hogging");

        axialNote.setWrapText(true);
        shearNote.setWrapText(true);
        bendingNote.setWrapText(true);
        Label structuralChecks = new Label("Structural Checks");

        this.beamLengthResult = new Label("No beam created");

        this.axResult = new Label("Ax: -- kN");
        this.ayResult = new Label("Ay: -- kN");
        this.byResult = new Label("By: -- kN");

        this.maxAxialResult =
                new Label("Maximum axial force: -- kN");

        this.maxShearResult =
                new Label("Maximum shear force: -- kN");

        this.maxBendingResult =
                new Label("Maximum bending moment: -- kN·m");

        this.equilibriumResult =
                new Label("Equilibrium: --");

        this.upliftResult =
                new Label("Support uplift: --");

        VBox axialSection = new VBox(5);
        VBox shearSection = new VBox(5);
        VBox bendingSection = new VBox(5);

        axialSection.getChildren().addAll(
                axial,
                axialNote,
                createDiagramStack(axialCanvas, axialTrackingCanvas),
                this.maxAxialResult);

        shearSection.getChildren().addAll(
                shear,
                shearNote,
                createDiagramStack(shearCanvas, shearTrackingCanvas),
                this.maxShearResult);

        bendingSection.getChildren().addAll(
                bending,
                bendingNote,
                createDiagramStack(bendingCanvas, bendingTrackingCanvas),
                this.maxBendingResult);

        results.getChildren().addAll(
                visualization,
                beamCanvas,
                this.beamLengthResult,

                reactions,
                this.axResult,
                this.ayResult,
                this.byResult,

                axialSection,
                shearSection,
                bendingSection,

                structuralChecks,
                this.equilibriumResult,
                this.upliftResult);

        results.setPadding(new Insets(15));

        // Stage 4: Create the status bar.
        HBox statusBar = new HBox(10);

        Label status = new Label("Status: Ready");
        this.sectionResult = new Label(
                "Move the mouse over a diagram to inspect a section.");

        sectionResult.setWrapText(true);
        sectionResult.getStyleClass().add("section-inspector");

        status.setWrapText(true);
        statusBar.getChildren().addAll(sectionResult, status);
        statusBar.setPadding(new Insets(10));
        statusBar.setAlignment(Pos.CENTER_LEFT);

        // Stage 5: Assign layouts to the BorderPane.
        ScrollPane sidebarScroll = new ScrollPane(sidebar);
        sidebarScroll.setFitToWidth(true);
        sidebarScroll.setPrefWidth(280);

        ScrollPane resultsScroll = new ScrollPane(results);
        resultsScroll.setFitToWidth(true);

        root.setTop(header);
        root.setLeft(sidebarScroll);
        root.setCenter(resultsScroll);
        root.setBottom(statusBar);

        // Stage 6: Register event handlers.
        // Handlers are registered once, after all controls have been initialized.

        // Create Beam event handler.
        createBeamButton.setOnAction(event -> {
            try {
                double length = Double.parseDouble(
                        lengthInput.getText());

                // Validate the proposed length before discarding the current beam.
                Beam newBeam = new Beam(length);

                if (this.beam != null
                        && this.beam.getLoadCount() > 0) {
                    boolean confirmed = confirmAction(
                            "Replace Beam",
                            "Creating a new beam will discard all "
                            + "existing loads. Continue?");

                    if (!confirmed) {
                        status.setText(
                                "Status: Beam creation cancelled");
                        return;
                    }
                }

                this.beam = newBeam;

                updateResults();

                status.setText(
                        "Status: Beam created successfully");
            } catch (NumberFormatException e) {
                status.setText(
                        "Error: Please enter a valid beam length");
            } catch (IllegalArgumentException e) {
                status.setText("Error: " + e.getMessage());
            }
        });
        // Allow keyboard submission of load parameters.
        magnitudeInput.setOnAction(event -> addLoadButton.fire());

        positionInput.setOnAction(event -> addLoadButton.fire());

        angleInput.setOnAction(event -> addLoadButton.fire());

        momentInput.setOnAction(event -> addLoadButton.fire());

        intensityInput.setOnAction(event -> addLoadButton.fire());

        startInput.setOnAction(event -> addLoadButton.fire());

        endInput.setOnAction(event -> addLoadButton.fire());

        lengthInput.setOnAction(event -> createBeamButton.fire());

        // Load type selection event handler.
        loadTypeInput.setOnAction(event -> {
            String selectedType = loadTypeInput.getValue();

            // Reuse the existing controls, showing only the selected load's fields.
            loadFields.getChildren().clear();

            if ("Point Load".equals(selectedType)) {
                loadFields.getChildren().addAll(
                        magnitudeLabel,
                        magnitudeInput,
                        positionLabel,
                        positionInput,
                        angleLabel,
                        angleInput);
                focusInput(magnitudeInput);
            } else if ("Applied Moment".equals(selectedType)) {
                loadFields.getChildren().addAll(
                        momentLabel,
                        momentInput,
                        positionLabel,
                        positionInput);
                focusInput(momentInput);
            } else if ("Uniform Distributed Load".equals(selectedType)) {
                loadFields.getChildren().addAll(
                        intensityLabel,
                        intensityInput,
                        startLabel,
                        startInput,
                        endLabel,
                        endInput,
                        angleLabel,
                        angleInput);
                focusInput(intensityInput);
            }
        });

        // Add Load event handler.
        addLoadButton.setOnAction(event -> {
            if (this.beam == null) {
                status.setText("Error: Create a beam first");
                return;
            }

            String selectedType = loadTypeInput.getValue();

            if (selectedType == null) {
                status.setText("Error: Select a load type");
                return;
            }

            try {
                // Translate UI units to solver units before constructing the load.
                Load load;

                switch (selectedType) {
                    case "Point Load": {
                        double magnitude = Double.parseDouble(
                                magnitudeInput.getText()) * NEWTONS_PER_KILONEWTON;

                        double position = parsePosition(positionInput.getText());

                        double angle = parseAngle(angleInput.getText());

                        load = new PointLoad(magnitude, position, angle);
                        break;
                    }

                    case "Applied Moment": {
                        double moment = Double.parseDouble(
                                momentInput.getText()) * NEWTONS_PER_KILONEWTON;

                        double position = parsePosition(positionInput.getText());

                        load = new MomentLoad(moment, position);
                        break;
                    }

                    case "Uniform Distributed Load": {
                        double intensity = Double.parseDouble(
                                intensityInput.getText()) * NEWTONS_PER_KILONEWTON;

                        double start = parsePosition(startInput.getText());

                        double end = parsePosition(endInput.getText());

                        double angle = parseAngle(angleInput.getText());

                        load = new DistributedLoad(
                                intensity, start, end, angle);
                        break;
                    }

                    default:
                        status.setText("Error: Unsupported load type");
                        return;
                }

                // Beam performs the final check that the load lies within its span.
                this.beam.addLoad(load);

                updateResults();

                status.setText(
                        "Status: " + selectedType + " added successfully");
                // Prepare the appropriate field for the next load.
                switch (selectedType) {

                    case "Point Load":
                        focusInput(magnitudeInput);
                        break;

                    case "Applied Moment":
                        focusInput(momentInput);
                        break;

                    case "Uniform Distributed Load":
                        focusInput(intensityInput);
                        break;

                    default:
                        break;
                }
            } catch (NumberFormatException e) {
                status.setText(
                        "Error: Please enter valid load parameters");
            } catch (IllegalArgumentException e) {
                status.setText("Error: " + e.getMessage());
            }
        });

        // Remove Load event handler.
        removeLoadButton.setOnAction(event -> {
            if (this.beam == null) {
                status.setText("Error: Create a beam first");
                return;
            }

            // The list follows the model's load order, so indices correspond.
            int selectedIndex = this.appliedLoadsList
                    .getSelectionModel().getSelectedIndex();

            if (selectedIndex == -1) {
                status.setText("Error: Select a load to remove");
                return;
            }

            try {
                this.beam.removeLoad(selectedIndex);

                updateResults();

                status.setText("Status: Load removed successfully");
            } catch (IllegalArgumentException e) {
                status.setText("Error: " + e.getMessage());
            }
        });

        // Allow keyboard removal of a selected load.
        appliedLoadsList.setOnKeyPressed(event -> {

            if (event.getCode() == KeyCode.DELETE) {

                if (appliedLoadsList.getSelectionModel()
                        .getSelectedItem() != null) {

                    removeLoadButton.fire();
                    event.consume();
                }
            }
        });

        // Enable removal only while a valid list item is selected.
        this.appliedLoadsList.getSelectionModel()
                .selectedIndexProperty()
                .addListener((observable, oldValue, newValue) -> {
            removeLoadButton.setDisable(newValue.intValue() == -1);
        });
        registerMouseTracking(axialCanvas);
        registerMouseTracking(shearCanvas);
        registerMouseTracking(bendingCanvas);

        // Stage 7: Apply styling.
        axial.setTextFill(AXIAL_DIAGRAM_COLOR);
        shear.setTextFill(SHEAR_DIAGRAM_COLOR);
        bending.setTextFill(BENDING_DIAGRAM_COLOR);
        root.setStyle("-fx-background-color: #151E19;");

        header.setStyle("-fx-background-color: #107C41;");

        sidebar.setStyle("-fx-background-color: #202E26;");

        results.setStyle("-fx-background-color: #151E19;");

        statusBar.setStyle("-fx-background-color: #0B4F2C;");

        title.setStyle(
                "-fx-text-fill: white; -fx-font-size: 24px;");

        subtitle.setStyle("-fx-text-fill: white;");

        beamConfiguration.getStyleClass().add("section-heading");
        beamConfiguration.setStyle("-fx-font-weight: bold;");
        loadInput.getStyleClass().add("section-heading");
        loadInput.setStyle("-fx-font-weight: bold;");
        appliedLoads.getStyleClass().add("section-heading");
        appliedLoads.setStyle("-fx-font-weight: bold;");
        axial.getStyleClass().add("axial-heading");
        shear.getStyleClass().add("shear-heading");
        bending.getStyleClass().add("bending-heading");
        axialNote.getStyleClass().add("diagram-note");
        shearNote.getStyleClass().add("diagram-note");
        bendingNote.getStyleClass().add("diagram-note");

        visualization.getStyleClass().add("section-heading");
        visualization.setStyle("-fx-font-weight: bold;");
        reactions.getStyleClass().add("section-heading");
        reactions.setStyle("-fx-font-weight: bold;");
        axial.setStyle("-fx-font-weight: bold;");
        shear.setStyle("-fx-font-weight: bold;");
        bending.setStyle("-fx-font-weight: bold;");
        structuralChecks.getStyleClass().add("section-heading");
        structuralChecks.setStyle("-fx-font-weight: bold;");

        createBeamButton.setMaxWidth(Double.MAX_VALUE);
        addLoadButton.setMaxWidth(Double.MAX_VALUE);

        // Stage 8: Create and display the scene.
        Rectangle2D screenBounds =
                Screen.getPrimary().getVisualBounds();

        double screenWidth = screenBounds.getWidth();
        double screenHeight = screenBounds.getHeight();

        Scene scene = new Scene(
                root, screenWidth * 0.85, screenHeight * 0.85);
        // Load the stylesheet from the same classpath location as this class.
        URL stylesheet = getClass().getResource("beamlab.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        } else {
            status.setText("Warning: beamlab.css not found");
            // Preserve visibility of labels even if the external stylesheet is missing.
            root.setStyle("-fx-background-color: #151E19; -fx-base: #202E26; "
                    + "-fx-text-background-color: white;");
        }

        primaryStage.setTitle("BeamLab - Structural Analysis");
        primaryStage.setScene(scene);
        primaryStage.show();
        primaryStage.centerOnScreen();
    }

    /**
     * Recalculates and displays the current beam results, then refreshes the
     * applied-load list and beam drawing. Resets the display if no beam exists.
     */
    private void updateResults() {
        clearSectionInspection();
        if (this.beam != null) {
            BeamSolver solver = new BeamSolver(this.beam);

            // Retrieve beam length.
            double length = this.beam.getLength();

            // Calculate support reactions in kN.
            double axKN = solver.calculateReactionAx() / NEWTONS_PER_KILONEWTON;
            double ayKN = solver.calculateReactionAy() / NEWTONS_PER_KILONEWTON;
            double byKN = solver.calculateReactionBy() / NEWTONS_PER_KILONEWTON;

            // Calculate maximum internal forces.
            double maxAxialKN =
                    solver.calculateMaxAxialForce() / NEWTONS_PER_KILONEWTON;

            double maxShearKN =
                    solver.calculateMaxShearForce() / NEWTONS_PER_KILONEWTON;

            double maxBendingKNm =
                    solver.calculateMaxBendingMoment() / NEWTONS_PER_KILONEWTON;

            // Update beam length.
            this.beamLengthResult.setText(
                    String.format("Beam Length: %.2f m", length));

            // Update support reactions.
            this.axResult.setText(
                    String.format("Ax: %.2f kN", cleanValue(axKN)));

            this.ayResult.setText(
                    String.format("Ay: %.2f kN", cleanValue(ayKN)));

            this.byResult.setText(
                    String.format("By: %.2f kN", cleanValue(byKN)));

            // Update maximum internal forces.
            this.maxAxialResult.setText(String.format(
                    "Maximum axial force: %.2f kN",
                    cleanValue(maxAxialKN)));

            this.maxShearResult.setText(String.format(
                    "Maximum shear force: %.2f kN",
                    cleanValue(maxShearKN)));

            this.maxBendingResult.setText(String.format(
                    "Maximum bending moment: %.2f kN·m",
                    cleanValue(maxBendingKNm)));
            drawDiagram(
                    axialCanvas,
                    solver.generateAxialDiagram(),
                    AXIAL_DIAGRAM_COLOR,
                    "kN");

            drawDiagram(
                    shearCanvas,
                    solver.generateShearDiagram(),
                    SHEAR_DIAGRAM_COLOR,
                    "kN");

            drawDiagram(
                    bendingCanvas,
                    solver.generateBendingMomentDiagram(),
                    BENDING_DIAGRAM_COLOR,
                    "kN·m");

            // Check equilibrium.
            if (solver.checkEquilibrium()) {
                this.equilibriumResult.setText(
                        "Equilibrium: Satisfied");

                this.equilibriumResult.setStyle(
                        "-fx-text-fill: #4ADE80;");
            } else {
                this.equilibriumResult.setText(
                        "Equilibrium: Failed");

                this.equilibriumResult.setStyle(
                        "-fx-text-fill: #FF7777;");
            }

            // Check roller support uplift.
            if (solver.hasSupportUplift()) {
                this.upliftResult.setText(
                        "Warning: Roller support uplift");

                this.upliftResult.setStyle(
                        "-fx-text-fill: #FF7777;");
            } else {
                this.upliftResult.setText(
                        "Support uplift: None detected");

                this.upliftResult.setStyle(
                        "-fx-text-fill: #4ADE80;");
            }
        } else {
            // Reset results when no beam exists.
            this.beamLengthResult.setText("No beam created");

            clearCanvas(axialCanvas);

            clearCanvas(shearCanvas);

            clearCanvas(bendingCanvas);

            this.axResult.setText("Ax: -- kN");
            this.ayResult.setText("Ay: -- kN");
            this.byResult.setText("By: -- kN");

            this.maxAxialResult.setText(
                    "Maximum axial force: -- kN");

            this.maxShearResult.setText(
                    "Maximum shear force: -- kN");

            this.maxBendingResult.setText(
                    "Maximum bending moment: -- kN·m");

            this.equilibriumResult.setText("Equilibrium: --");
            this.equilibriumResult.setStyle("");

            this.upliftResult.setText("Support uplift: --");
            this.upliftResult.setStyle("");
        }

        // Refresh the list and canvas from the same model used by the solver.
        updateLoadList();
        drawBeam();
    }

    /**
     * Rebuilds the displayed load descriptions in the same order as the
     * underlying beam model, preserving the index used for load removal.
     */
    private void updateLoadList() {
        // Rebuild rather than append to avoid stale or duplicate load entries.
        this.appliedLoadsList.getItems().clear();

        if (this.beam == null) {
            return;
        }

        int loadNumber = 1;

        for (Load load : this.beam.getLoads()) {
            String description;

            if (load instanceof PointLoad) {
                PointLoad point = (PointLoad) load;

                description = String.format(
                        "%d. Point: %.2f kN at %.2f m (%.1f°)",
                        loadNumber,
                        point.getMagnitude() / NEWTONS_PER_KILONEWTON,
                        point.getPosition(),
                        point.getAngle());
            } else if (load instanceof MomentLoad) {
                MomentLoad moment = (MomentLoad) load;

                description = String.format(
                        "%d. Moment: %.2f kN·m at %.2f m",
                        loadNumber,
                        moment.getMoment() / NEWTONS_PER_KILONEWTON,
                        moment.getPosition());
            } else if (load instanceof DistributedLoad) {
                DistributedLoad distributed = (DistributedLoad) load;

                description = String.format(
                        "%d. UDL: %.2f kN/m, %.2f-%.2f m (%.1f°)",
                        loadNumber,
                        distributed.getIntensity() / NEWTONS_PER_KILONEWTON,
                        distributed.getStartPosition(),
                        distributed.getEndPosition(),
                        distributed.getAngle());
            } else {
                description = loadNumber + ". Unknown load type";
            }

            this.appliedLoadsList.getItems().add(description);

            loadNumber++;
        }
    }

    /**
     * Displays a confirmation dialog before a potentially destructive action.
     *
     * @param title the dialog title
     * @param message the confirmation message
     * @return true if the user selects OK; false on cancellation or dismissal
     */
    private boolean confirmAction(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        // Give confirmation dialogs the same theme as the main window.
        URL stylesheet = getClass().getResource("beamlab.css");
        if (stylesheet != null) {
            alert.getDialogPane().getStylesheets().add(
                    stylesheet.toExternalForm());
        }

        return alert.showAndWait()
                .filter(response -> response == ButtonType.OK)
                .isPresent();
    }

    /**
     * Suppresses negative zero and negligible values in two-decimal output.
     * This affects display only and does not alter solver results.
     *
     * @param value the value in display units
     * @return zero if the magnitude is below the display tolerance; otherwise the value
     */
    private double cleanValue(double value) {
        return Math.abs(value) < DISPLAY_ZERO_TOLERANCE ? 0.0 : value;
    }

    /**
     * Clears the canvas and draws the current beam, its supports, and all
     * recognized applied loads. Does nothing further if no beam exists.
     */
    private void drawBeam() {
        GraphicsContext gc = beamCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, beamCanvas.getWidth(), beamCanvas.getHeight());

        if (this.beam == null) {
            return;
        }

        double startX = BEAM_PADDING;
        double endX = beamCanvas.getWidth() - BEAM_PADDING;
        double beamY = beamCanvas.getHeight() / 2;
        double centerX = (startX + endX) / 2;

        gc.setStroke(BEAM_COLOR);
        gc.setLineWidth(5);
        gc.strokeLine(startX, beamY, endX, beamY);

        gc.setFill(BEAM_COLOR);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(String.format("%.2f m", beam.getLength()),
                centerX, beamY + 20);
        gc.fillText("A", startX, beamY + 35);
        gc.fillText("B", endX, beamY + 35);
        drawPinSupport(gc, startX, beamY);
        drawRollerSupport(gc, endX, beamY);

        for (Load load : beam.getLoads()) {
            if (load instanceof PointLoad) {
                drawPointLoad(gc, (PointLoad) load, startX, endX, beamY);
            } else if (load instanceof MomentLoad) {
                drawMomentLoad(gc, (MomentLoad) load, startX, endX, beamY);
            } else if (load instanceof DistributedLoad) {
                drawDistributedLoad(gc, (DistributedLoad) load, startX, endX, beamY);
            }
        }
    }

    /**
     * Focuses the specified input field and selects its contents
     * to allow immediate entry of a new value.
     *
     * @param field the text field to focus
     */
    private void focusInput(TextField field) {
        field.requestFocus();
        field.selectAll();
    }

    /**
     * Converts a position along the beam into a horizontal canvas coordinate.
     *
     * @param position the distance from support A in meters
     * @param startX the horizontal pixel coordinate of support A
     * @param endX the horizontal pixel coordinate of support B
     * @return the corresponding horizontal canvas coordinate
     */
    private double positionToPixel(double position,
            double startX, double endX) {
        // Normalize the engineering coordinate, then scale to canvas pixels.
        double ratio = position / beam.getLength();
        return startX + ratio * (endX - startX);
    }

    /**
     * Draws the triangular pin support and its ground line.
     *
     * @param gc the graphics context used to draw the support
     * @param x the horizontal coordinate of the pin
     * @param y the vertical coordinate of the beam
     */
    private void drawPinSupport(GraphicsContext gc, double x, double y) {
        gc.setStroke(BEAM_COLOR);
        gc.setLineWidth(1.5);

        double[] xPoints = {x - 10, x + 10, x};
        double[] yPoints = {y + 15, y + 15, y};

        gc.strokePolygon(xPoints, yPoints, 3);

        gc.strokeLine(x - 15, y + 15, x + 15, y + 15);
    }

    /**
     * Draws the triangular roller support, rollers, and ground line.
     *
     * @param gc the graphics context used to draw the support
     * @param x the horizontal coordinate of the roller support
     * @param y the vertical coordinate of the beam
     */
    private void drawRollerSupport(GraphicsContext gc, double x, double y) {
        gc.setStroke(BEAM_COLOR);
        gc.setLineWidth(1.5);

        double[] xPoints = {x - 10, x + 10, x};
        double[] yPoints = {y + 15, y + 15, y};

        gc.strokePolygon(xPoints, yPoints, 3);

        gc.strokeOval(x - 10, y + 15, 5, 5);
        gc.strokeOval(x - 2.5, y + 15, 5, 5);
        gc.strokeOval(x + 5, y + 15, 5, 5);

        gc.strokeLine(x - 15, y + 20, x + 15, y + 20);
    }

    /**
     * Draws two arrowhead segments at the specified tip using a 30-degree
     * half-angle relative to the arrow direction.
     *
     * @param gc the graphics context used to draw the arrowhead
     * @param x the horizontal coordinate of the arrow tip
     * @param y the vertical coordinate of the arrow tip
     * @param angle the counterclockwise direction from positive x in degrees
     */
    private void drawArrowHead(GraphicsContext gc, double x, double y, double angle) {
        double rad = Math.toRadians(angle);

        double leftX = x - ARROW_HEAD_SIZE * Math.cos(rad + Math.PI / 6);
        double leftY = y + ARROW_HEAD_SIZE * Math.sin(rad + Math.PI / 6);

        double rightX = x - ARROW_HEAD_SIZE * Math.cos(rad - Math.PI / 6);
        double rightY = y + ARROW_HEAD_SIZE * Math.sin(rad - Math.PI / 6);

        gc.strokeLine(x, y, leftX, leftY);
        gc.strokeLine(x, y, rightX, rightY);
    }

    /**
     * Draws a circular arrow to represent a signed applied couple.
     * Positive moments are counterclockwise and negative moments clockwise.
     * A zero moment produces no arrow.
     *
     * @param gc the graphics context used to draw the arrow
     * @param x the horizontal coordinate of the moment center
     * @param y the vertical coordinate of the moment center
     * @param moment the signed applied moment in N·m
     */
    private void drawMomentArrow(GraphicsContext gc, double x,
            double y, double moment) {
        if (moment == 0) {
            return;
        }

        double radius = 20;
        double startAngle = 0;
        double extent = moment > 0 ? 270 : -270;

        // Draw the circular arc.
        gc.strokeArc(x - radius, y - radius,
                2 * radius, 2 * radius,
                startAngle, extent, ArcType.OPEN);

        // Calculate the endpoint coordinates.
        double endAngle = startAngle + extent;
        double rad = Math.toRadians(endAngle);

        // Canvas y increases downward, unlike the engineering y-axis.
        double tipX = x + radius * Math.cos(rad);
        double tipY = y - radius * Math.sin(rad);

        // The arrowhead is tangent to the arc in the direction of rotation.
        double tangentAngle = endAngle + (moment > 0 ? 90 : -90);

        // Draw the arrowhead.
        drawArrowHead(gc, tipX, tipY, tangentAngle);
    }

    /**
     * Draws an applied moment and its signed label in kN·m.
     *
     * @param gc the graphics context used to draw the load
     * @param load the applied moment to visualize
     * @param startX the horizontal pixel coordinate of support A
     * @param endX the horizontal pixel coordinate of support B
     * @param beamY the vertical coordinate of the beam
     */
    private void drawMomentLoad(GraphicsContext gc, MomentLoad load,
            double startX, double endX, double beamY) {
        if (load.getMoment() == 0) {
            return;
        }

        double loadX = positionToPixel(
                load.getPosition(), startX, endX);

        gc.setStroke(MOMENT_LOAD_COLOR);
        gc.setLineWidth(2);
        gc.setFill(MOMENT_LOAD_COLOR);

        drawMomentArrow(gc, loadX, beamY, load.getMoment());

        double labelX = loadX;
        double labelY = beamY - 30;

        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(String.format("%+.2f kN·m",
                load.getMoment() / NEWTONS_PER_KILONEWTON), labelX, labelY);
    }

    /**
     * Draws equally spaced, parallel arrows over a uniform distributed load,
     * connects their tails, and labels the intensity in kN/m.
     *
     * @param gc the graphics context used to draw the load
     * @param load the uniform distributed load to visualize
     * @param startX the horizontal pixel coordinate of support A
     * @param endX the horizontal pixel coordinate of support B
     * @param beamY the vertical coordinate of the beam
     */
    private void drawDistributedLoad(GraphicsContext gc,
            DistributedLoad load,
            double startX, double endX,
            double beamY) {
        if (load.getIntensity() == 0) {
            return;
        }

        double startLoadX = positionToPixel(
                load.getStartPosition(), startX, endX);

        double endLoadX = positionToPixel(
                load.getEndPosition(), startX, endX);

        gc.setStroke(DISTRIBUTED_LOAD_COLOR);
        gc.setLineWidth(2);
        gc.setFill(DISTRIBUTED_LOAD_COLOR);

        // Calculate arrow spacing.
        double loadWidth = endLoadX - startLoadX;

        int intervals = Math.max(1,
                (int) Math.ceil(loadWidth / 25));

        double spacing = loadWidth / intervals;

        // Draw equally spaced arrows.
        for (int i = 0; i <= intervals; i++) {
            double arrowX = startLoadX + i * spacing;
            drawArrow(gc, arrowX, beamY, load.getAngle());
        }

        // Use the same tail offset as drawArrow so the connecting line is exact.
        double rad = Math.toRadians(load.getAngle());

        double offsetX = -ARROW_LENGTH * Math.cos(rad);
        double offsetY = ARROW_LENGTH * Math.sin(rad);

        // Connect the arrow tails.
        gc.strokeLine(
                startLoadX + offsetX, beamY + offsetY,
                endLoadX + offsetX, beamY + offsetY);

        // Label the distributed load.
        double labelX = (startLoadX + endLoadX) / 2 + offsetX;
        double labelY = beamY + offsetY
                + (offsetY > 0 ? 15 : -10);

        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(String.format("%.2f kN/m",
                load.getIntensity() / NEWTONS_PER_KILONEWTON), labelX, labelY);
    }

    /**
     * Draws a fixed-length force arrow whose tip lies at the specified point.
     * Its direction is determined by the engineering angle, not its magnitude.
     *
     * @param gc the graphics context used to draw the arrow
     * @param x the horizontal coordinate of the arrow tip
     * @param y the vertical coordinate of the arrow tip
     * @param angle the counterclockwise direction from positive x in degrees
     */
    private void drawArrow(GraphicsContext gc, double x, double y, double angle) {
        double rad = Math.toRadians(angle);

        // Work backward from the tip at the load's point of application.
        // The canvas y-axis reverses the sign of the engineering y-coordinate.
        double startX = x - ARROW_LENGTH * Math.cos(rad);
        double startY = y + ARROW_LENGTH * Math.sin(rad);

        gc.strokeLine(startX, startY, x, y);

        drawArrowHead(gc, x, y, angle);
    }

    /**
     * Draws a point load at its position, with a force arrow and a kN label.
     *
     * @param gc the graphics context used to draw the load
     * @param load the point load to visualize
     * @param startX the horizontal pixel coordinate of support A
     * @param endX the horizontal pixel coordinate of support B
     * @param beamY the vertical coordinate of the beam
     */
    private void drawPointLoad(GraphicsContext gc, PointLoad load,
            double startX, double endX, double beamY) {
        if (load.getMagnitude() == 0) {
            return;
        }
        double loadX = positionToPixel(
                load.getPosition(), startX, endX);

        gc.setStroke(POINT_LOAD_COLOR);
        gc.setFill(POINT_LOAD_COLOR);
        gc.setLineWidth(2);

        drawArrow(gc, loadX, beamY, load.getAngle());

        double rad = Math.toRadians(load.getAngle());
        // Place the label beyond the tail, away from the beam.
        double labelDistance = ARROW_LENGTH + LABEL_OFFSET;

        double labelX = loadX - labelDistance * Math.cos(rad);
        double labelY = beamY + labelDistance * Math.sin(rad);

        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(String.format("%.2f kN",
                load.getMagnitude() / NEWTONS_PER_KILONEWTON), labelX, labelY);
    }

    /**
     * Draws an internal force or bending moment diagram using
     * automatically scaled engineering data.
     *
     * @param canvas the canvas on which to draw the diagram
     * @param points the ordered diagram coordinates
     * @param diagramColor the color of the diagram
     * @param unit the engineering unit used for display labels
     */
    private void drawDiagram(Canvas canvas,
            ArrayList<DiagramPoint> points,
            Color diagramColor,
            String unit) {

        // Stage 1: Clear the canvas and validate the data.
        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

        if (this.beam == null || points == null || points.isEmpty()) {
            return;
        }

        // Stage 2: Determine the diagram magnitude and extrema.
        double maxValue = 0;

        DiagramPoint maximumPoint = points.get(0);
        DiagramPoint minimumPoint = points.get(0);

        for (DiagramPoint point : points) {

            maxValue = Math.max(maxValue, Math.abs(point.getValue()));

            if (point.getValue() > maximumPoint.getValue()) {
                maximumPoint = point;
            }

            if (point.getValue() < minimumPoint.getValue()) {
                minimumPoint = point;
            }
        }

        // Prevent division by zero for an unloaded diagram.
        boolean zeroDiagram =
                maxValue < DIAGRAM_ZERO_TOLERANCE;

        if (zeroDiagram) {
            maxValue = 1.0;
        }

        // Stage 3: Calculate drawing boundaries and scales.
        double verticalPadding = DIAGRAM_VERTICAL_PADDING;
        double startX = BEAM_PADDING;
        double endX = canvas.getWidth() - BEAM_PADDING;
        double zeroY = canvas.getHeight() / 2.0;

        double horizontalScale =
                (endX - startX) / beam.getLength();

        double verticalScale =
                (canvas.getHeight() - 2 * verticalPadding)
                / (2 * maxValue);

        // Stage 4: Draw the axes.
        gc.setStroke(AXIS_COLOR);
        gc.setLineWidth(1);

        gc.strokeLine(startX, zeroY, endX, zeroY);

        gc.strokeLine(
                startX, verticalPadding,
                startX, canvas.getHeight() - verticalPadding);

        // Stage 5: Shade the area between the diagram and the zero axis.
        gc.save();

        gc.setFill(diagramColor);
        gc.setGlobalAlpha(0.2);

        for (int i = 1; i < points.size(); i++) {

            DiagramPoint previousPoint = points.get(i - 1);
            DiagramPoint currentPoint = points.get(i);

            double x1 = startX
                    + previousPoint.getPosition() * horizontalScale;

            double x2 = startX
                    + currentPoint.getPosition() * horizontalScale;

            double v1 = previousPoint.getValue();
            double v2 = currentPoint.getValue();

            double y1 = zeroY - v1 * verticalScale;
            double y2 = zeroY - v2 * verticalScale;

            // Vertical discontinuities have no area.
            if (x1 == x2) {
                continue;
            }

            // Check whether the segment crosses the zero axis.
            if ((v1 > 0 && v2 < 0) || (v1 < 0 && v2 > 0)) {

                double crossingX =
                        x1 - v1 * (x2 - x1) / (v2 - v1);

                // Shade the first triangle.
                gc.fillPolygon(
                        new double[]{x1, x1, crossingX},
                        new double[]{zeroY, y1, zeroY},
                        3);

                // Shade the second triangle.
                gc.fillPolygon(
                        new double[]{crossingX, x2, x2},
                        new double[]{zeroY, y2, zeroY},
                        3);

            } else {

                // Shade the entire segment using a quadrilateral.
                gc.fillPolygon(
                        new double[]{x1, x1, x2, x2},
                        new double[]{zeroY, y1, y2, zeroY},
                        4);
            }
        }

        gc.restore();

        // Stage 6: Plot and connect the diagram points.
        gc.setStroke(diagramColor);
        gc.setFill(diagramColor);
        gc.setLineWidth(2);

        for (int i = 0; i < points.size(); i++) {

            DiagramPoint point = points.get(i);

            double x = startX
                    + point.getPosition() * horizontalScale;

            double y = zeroY
                    - point.getValue() * verticalScale;

            if (i > 0) {

                DiagramPoint previousPoint = points.get(i - 1);

                double prevX = startX
                        + previousPoint.getPosition() * horizontalScale;

                double prevY = zeroY
                        - previousPoint.getValue() * verticalScale;

                gc.strokeLine(prevX, prevY, x, y);
            }
        }

        // Stage 7: Add value and position labels.
        int divisions = 5;

        gc.setFill(AXIS_COLOR);
        gc.setTextAlign(TextAlignment.CENTER);

        for (int i = 0; i <= divisions; i++) {

            double position =
                    beam.getLength() * i / divisions;

            double x =
                    startX + position * horizontalScale;

            gc.fillText(
                    String.format("%.2f", position),
                    x,
                    canvas.getHeight() - 24);
        }

        gc.setTextAlign(TextAlignment.RIGHT);

        if (zeroDiagram) {

            gc.fillText("0.00", startX - 8, zeroY + 4);

        } else {

            for (int i = -2; i <= 2; i++) {

                double value = maxValue * i / 2.0;
                double y = zeroY - value * verticalScale;

                gc.fillText(
                        String.format("%.2f",
                        value / NEWTONS_PER_KILONEWTON),
                        startX - 8,
                        y + 4);
            }
        }

        if (maximumPoint.getValue() > DIAGRAM_ZERO_TOLERANCE) {
            drawDiagramLabel(gc, maximumPoint, startX,
                    zeroY, horizontalScale, verticalScale,
                    diagramColor, unit);
        }

        if (minimumPoint.getValue() < -DIAGRAM_ZERO_TOLERANCE) {
            drawDiagramLabel(gc, minimumPoint, startX,
                    zeroY, horizontalScale, verticalScale,
                    diagramColor, unit);
        }
        gc.setFill(AXIS_COLOR);
        gc.setTextAlign(TextAlignment.CENTER);

        gc.fillText(
                "Position along beam (m)",
                (startX + endX) / 2.0,
                canvas.getHeight() - 5);

    }

    /**
     * Converts a horizontal canvas pixel to a beam position, clamped to the span.
     *
     * @param canvas the diagram canvas being inspected
     * @param mouseX the horizontal mouse coordinate in pixels
     * @return the position along the beam in meters
     * @throws IllegalStateException if no beam exists
     */
    private double pixelToPosition(
            Canvas canvas, double mouseX) {
        if (beam == null) {
            throw new IllegalStateException("No beam has been created.");
        }

        // Calculate the available plotting width.
        double plottingWidth = canvas.getWidth() - 2 * BEAM_PADDING;

        // Calculate the horizontal scale.
        double horizontalScale = plottingWidth / beam.getLength();

        // Convert the pixel coordinate to meters.
        double position = (mouseX - BEAM_PADDING) / horizontalScale;

        // Restrict the position to the beam boundaries.
        position = Math.max(0, Math.min(beam.getLength(), position));

        // Return the engineering position.
        return position;
    }

    /**
     * Interprets a numerical angle or directional keyword.
     * Normalizes the resulting angle to the range [0, 360).
     *
     * @param input the angle or direction entered by the user
     * @return the normalized angle in degrees
     * @throws IllegalArgumentException if the input is invalid
     */
    private double parseAngle(String input) {

        String value = input.trim();

        double angle;

        // Interpret directional keywords.
        if (value.equalsIgnoreCase("up")) {
            angle = 90.0;
        } else if (value.equalsIgnoreCase("down")) {
            angle = 270.0;
        } else if (value.equalsIgnoreCase("left")) {
            angle = 180.0;
        } else if (value.equalsIgnoreCase("right")) {
            angle = 0.0;
        } else {

            // Parse numerical input.
            try {
                angle = Double.parseDouble(value);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        "Invalid angle input: " + input);
            }
        }

        // Reject non-finite numerical values.
        if (!Double.isFinite(angle)) {
            throw new IllegalArgumentException(
                    "Angle must be a finite number.");
        }

        // Normalize the angle and return the result.
        return Load.normalizeAngle(angle);
    }
    /**
     * Updates the interactive section inspector using the exact
     * internal forces calculated at the specified beam position.
     *
     * @param position the section position in meters
     */
    private void updateSectionInspection(double position) {

        if (this.beam == null) {
            return;
        }

        BeamSolver solver = new BeamSolver(this.beam);

        // Calculate internal forces in display units.
        double axialForceKN =
                solver.calculateAxialForce(position)
                / NEWTONS_PER_KILONEWTON;

        double shearForceKN =
                solver.calculateShearForce(position)
                / NEWTONS_PER_KILONEWTON;

        double bendingMomentKNm =
                solver.calculateBendingMoment(position)
                / NEWTONS_PER_KILONEWTON;

        // Synchronize the tracking lines across all three diagrams.
        drawTrackingLine(axialTrackingCanvas, position);
        drawTrackingLine(shearTrackingCanvas, position);
        drawTrackingLine(bendingTrackingCanvas, position);

        // Display the exact engineering values.
        sectionResult.setText(String.format(
                "Position: %.2f m | Axial: %+.2f kN | "
                + "Shear: %+.2f kN | Moment: %+.2f kN·m",
                position,
                cleanValue(axialForceKN),
                cleanValue(shearForceKN),
                cleanValue(bendingMomentKNm)));
    }

    /**
     * Draws a vertical tracking line at the specified beam position
     * on a transparent diagram overlay.
     *
     * @param overlay the transparent tracking canvas
     * @param position the section position in meters
     */
    private void drawTrackingLine(Canvas overlay,
            double position) {

        GraphicsContext gc = overlay.getGraphicsContext2D();

        // Remove the previous tracking line.
        gc.clearRect(
                0, 0, overlay.getWidth(), overlay.getHeight());

        if (this.beam == null) {
            return;
        }

        // Convert the engineering position into a pixel coordinate.
        double x = positionToPixel(
                position,
                BEAM_PADDING,
                overlay.getWidth() - BEAM_PADDING);

        // Configure the tracking line's appearance.
        gc.save();

        gc.setStroke(TRACKING_LINE_COLOR);
        gc.setLineWidth(1.0);
        gc.setGlobalAlpha(0.8);
        gc.setLineDashes(5.0, 5.0);

        // Restrict the line to the diagram's plotting area.
        gc.strokeLine(
                x, DIAGRAM_VERTICAL_PADDING,
                x, overlay.getHeight() - DIAGRAM_VERTICAL_PADDING);

        gc.restore();
    }

    /**
     * Annotates a significant diagram point with a colored marker
     * and its signed engineering value.
     *
     * @param gc the graphics context used to draw the annotation
     * @param point the diagram point to annotate
     * @param startX the horizontal pixel coordinate of support A
     * @param zeroY the vertical coordinate of the zero axis
     * @param horizontalScale the horizontal scale in pixels per meter
     * @param verticalScale the vertical scale in pixels per engineering unit
     * @param diagramColor the color of the annotation
     * @param unit the displayed unit of force or moment
     */
    private void drawDiagramLabel(
            GraphicsContext gc,
            DiagramPoint point,
            double startX,
            double zeroY,
            double horizontalScale,
            double verticalScale,
            Color diagramColor,
            String unit) {

        // Convert engineering coordinates to canvas coordinates.
        double x = startX + point.getPosition() * horizontalScale;
        double y = zeroY - point.getValue() * verticalScale;

        gc.save();
        gc.setFill(diagramColor);

        // Adjust horizontal alignment near the beam endpoints.
        double positionRatio =
                point.getPosition() / beam.getLength();

        if (positionRatio < 0.1) {
            gc.setTextAlign(TextAlignment.LEFT);
        } else if (positionRatio > 0.9) {
            gc.setTextAlign(TextAlignment.RIGHT);
        } else {
            gc.setTextAlign(TextAlignment.CENTER);
        }

        // Position the label above positive values
        // and below negative values.
        double labelY;

        if (point.getValue() > 0) {
            labelY = y - 10;
        } else {
            labelY = y + 15;
        }

        // Draw a marker at the significant point.
        gc.fillOval(x - 3, y - 3, 6, 6);

        // Display the signed value in kN or kN·m.
        gc.fillText(
                String.format("%+.2f %s",
                point.getValue() / NEWTONS_PER_KILONEWTON,
                unit),
                x, labelY);

        gc.restore();
    }

    /**
     * Converts a position input into a distance along the beam.
     * Accepts numerical values and predefined position keywords.
     *
     * @param input the position entered by the user
     * @return the position in meters
     * @throws IllegalArgumentException if the input is invalid
     */
    private double parsePosition(String input) {

        if (this.beam == null) {
            throw new IllegalArgumentException(
                    "Create a beam first.");
        }

        String value = input.trim();

        double position;

        if (value.equalsIgnoreCase("start")) {
            position = 0.0;

        } else if (value.equalsIgnoreCase("end")) {
            position = beam.getLength();

        } else if (value.equalsIgnoreCase("middle")) {
            position = beam.getLength() / 2.0;

        } else {
            position = Double.parseDouble(value);
        }

        if (!Double.isFinite(position)
                || position < 0
                || position > beam.getLength()) {

            throw new IllegalArgumentException(
                    "Position must be within the beam length.");
        }

        return position;
    }

    /**
     * Clears all section-tracking overlays and resets
     * the interactive section inspector.
     */
    private void clearSectionInspection() {

        clearCanvas(axialTrackingCanvas);
        clearCanvas(shearTrackingCanvas);
        clearCanvas(bendingTrackingCanvas);

        sectionResult.setText(
                "Move the mouse over a diagram to inspect a section.");
    }

    /**
     * Places a transparent tracking canvas over a diagram canvas.
     *
     * @param diagram the canvas containing the engineering diagram
     * @param overlay the transparent mouse-tracking canvas
     * @return the layered diagram container
     */
    private StackPane createDiagramStack(
            Canvas diagram, Canvas overlay) {

        overlay.setMouseTransparent(true);

        StackPane stack = new StackPane(diagram, overlay);

        stack.setAlignment(Pos.TOP_LEFT);

        return stack;
    }
    /**
     * Removes all existing graphics from the specified canvas.
     *
     * @param canvas the canvas to clear
     */
    private void clearCanvas(Canvas canvas) {
        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.clearRect(
                0, 0, canvas.getWidth(), canvas.getHeight());
    }
    /**
     * Registers mouse movement and exit handlers for a diagram.
     *
     * @param canvas the diagram canvas to monitor
     */
    private void registerMouseTracking(Canvas canvas) {

        canvas.setOnMouseMoved(event -> {

            // Prevent inspection before a beam has been created.
            if (this.beam == null) {
                return;
            }

            double position = pixelToPosition(
                    canvas, event.getX());

            updateSectionInspection(position);
        });

        // Reset the inspector when the mouse leaves the diagram.
        canvas.setOnMouseExited(event -> {
            clearSectionInspection();
        });
    }

    /**
     * Launches the JavaFX application.
     *
     * @param args command-line arguments supplied to the application
     */
    public static void main(String[] args) {
        launch(args);
    }
}
