package hospital.ui;
import hospital.auth.AccountService;
import hospital.auth.Permission;
import hospital.auth.Role;
import hospital.auth.Session;
import hospital.auth.UserAccount;
import hospital.doctor.MyAppointmentsView;
import hospital.medical.MedicalRecordsView;
import hospital.medical.PatientHistoryView;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.sql.SQLException;

import static hospital.auth.Permission.MANAGE_USERS;

public final class Navigator {
    @FunctionalInterface
    public interface ProtectedView {
        Parent create(UserAccount user) throws SQLException;
    }

    private static final Image HOSPITAL_LOGO = new Image(
            Navigator.class.getResource("/hospital/hospital-logo.jpg").toExternalForm());

    private final Stage stage;
    private final Session session;
    private final AccountService accounts;
    private final Scene scene;
    private final BorderPane dashboardLayout = new BorderPane();

    public Navigator(Stage stage, Session session, AccountService accounts) {
        this.stage = stage;
        this.session = session;
        this.accounts = accounts;
        scene = new Scene(new StackPane(), 1120, 670);
        scene.getStylesheets().add(Navigator.class.getResource("/hospital/app.css").toExternalForm());
        stage.setScene(scene);
        stage.getIcons().add(HOSPITAL_LOGO);
        stage.setTitle("Hospital Management");
    }

    public void showLogin() {
        session.logout();
        dashboardLayout.setLeft(null);
        dashboardLayout.setCenter(null);
        TextField username = new TextField();
        PasswordField password = new PasswordField();
        Label usernameLabel = new Label("Username");
        usernameLabel.setLabelFor(username);
        Label passwordLabel = new Label("Password");
        passwordLabel.setLabelFor(password);
        Label error = new Label();
        error.setWrapText(true);
        error.getStyleClass().add("error");
        Button signIn = new Button("Sign in");
        signIn.setDefaultButton(true);
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setOnAction(event -> {
            try {
                accounts.login(username.getText(), password.getText());
                showDashboard();
            } catch (SQLException | IllegalArgumentException | SecurityException failure) {
                error.setText(message(failure));
            } finally {
                password.clear();
            }
        });
        username.setPromptText("Enter your username");
        password.setPromptText("Enter your password");
        Label title = heading("Sign in");
        Label subtitle = new Label("Access your hospital workspace");
        subtitle.getStyleClass().add("muted-text");
        VBox card = new VBox(10, title, subtitle, usernameLabel, username,
                passwordLabel, password, signIn, error);
        card.setMaxSize(380, VBox.USE_PREF_SIZE);
        card.getStyleClass().add("login-card");
        StackPane form = new StackPane(card);
        form.getStyleClass().add("login-form");
        HBox.setHgrow(form, Priority.ALWAYS);

        Label name = new Label("Hospital\nManagement");
        name.getStyleClass().add("login-brand");
        VBox identityPanel = new VBox(10, medicalMark(), name);
        identityPanel.getStyleClass().add("login-identity");
        VBox brand = new VBox(identityPanel);
        brand.setFillWidth(false);
        brand.getStyleClass().add("login-hero");
        brand.setAlignment(Pos.BOTTOM_LEFT);
        brand.setMinWidth(238);
        brand.setPrefWidth(410);
        HBox layout = new HBox(brand, form);
        layout.getStyleClass().add("login-layout");
        scene.setRoot(layout);
    }

    public void showDashboard() {
        showProtected(null, user -> {
            Label title = heading("Welcome, " + user.fullName());
            title.setWrapText(true);

            Label role = new Label(user.role().toString());
            role.getStyleClass().add("dashboard-role");

            VBox welcome = new VBox(10, medicalMark(), title, role);
            welcome.setAlignment(Pos.CENTER_LEFT);
            welcome.setMinWidth(0);
            HBox.setHgrow(welcome, Priority.ALWAYS);
            HBox banner = new HBox(welcome);
            banner.setAlignment(Pos.CENTER_LEFT);
            banner.getStyleClass().add("overview-banner");
            FlowPane shortcuts = new FlowPane(14, 14);
            if (Permission.READ_PATIENTS.allows(user.role())) {
                shortcuts.getChildren().add(shortcut("Patients", "Search patient profiles", this::showPatients));
            }
            if (Permission.READ_APPOINTMENTS.allows(user.role())
                    && user.role() != Role.DOCTOR) {
                shortcuts.getChildren().add(shortcut("Appointments", "Open the appointment schedule", this::showAppointments));
            }
            if (Permission.READ_DOCTORS.allows(user.role())) {
                shortcuts.getChildren().add(shortcut("Doctors", "Open the doctor directory", this::showDoctors));
            }
            if (Permission.READ_DEPARTMENTS.allows(user.role())) {
                shortcuts.getChildren().add(shortcut("Departments", "Find hospital departments", this::showDepartments));
            }
            if (user.role() == Role.DOCTOR && user.doctorId() != null) {
                shortcuts.getChildren().addAll(
                        shortcut("My Appointments", "View your schedule", this::showMyAppointments),
                        shortcut("Medical Records", "Open your clinical records", this::showMedicalRecords),
                        shortcut("Patient History", "Review your patients’ records", this::showPatientHistory));
            }

            if (user.role() == Role.ADMINISTRATOR) {
                shortcuts.getChildren().add(
                        shortcut(
                                "Medical Records",
                                "View patient medical records",
                                this::showMedicalRecords
                        )
                );
            }
            if (MANAGE_USERS.allows(user.role())) {
                shortcuts.getChildren().add(shortcut("Users", "Open account management", this::showUsers));
            }

            VBox overview = new VBox(20, banner);
            if (!shortcuts.getChildren().isEmpty()) {
                Label section = new Label("Quick access");
                section.getStyleClass().add("section-heading");
                overview.getChildren().addAll(section, shortcuts);
            }
            overview.getStyleClass().add("dashboard-overview");
            return overview;
        });
    }

    public void showUsers() {
        showProtected(MANAGE_USERS, user ->
                new UsersView(stage, accounts, this).create());
    }

    public void showPatients() {
        showProtected(Permission.READ_PATIENTS, user ->
                new PatientsView(session));
    }

    public void showAppointments() {
        showProtected(Permission.READ_APPOINTMENTS, user ->
                new AppointmentsView(session));
    }

    public void showDoctors() {
        showProtected(Permission.READ_DOCTORS, user -> DirectoryView.doctors(accounts, Permission.MANAGE_DOCTORS.allows(user.role()), this::showDoctors));
    }

    public void showDepartments() {
        showProtected(Permission.READ_DEPARTMENTS, user -> DirectoryView.departments());
    }

    public void showMyAppointments() {
        showProtected(Permission.READ_APPOINTMENTS, user ->
                new MyAppointmentsView(this, user).create());
    }

    public void showMedicalRecords() {
        showProtected(Permission.READ_MEDICAL_RECORDS, user ->
                new MedicalRecordsView(this, user).create());
    }

    public void showPatientHistory() {
        showProtected(Permission.READ_MEDICAL_RECORDS, true, user ->
                new PatientHistoryView(this, user).create());
    }

    public void showProtected(Permission permission, ProtectedView view) {
        showProtected(permission, false, view);
    }

    private void showProtected(Permission permission, boolean history, ProtectedView view) {
        try {
            UserAccount user = permission == null
                    ? session.requireSignedIn()
                    : session.require(permission);

            Parent content = view.create(user);

            // Keep enough room for the existing toolbars in smaller windows.
            if (content instanceof Region region) {
                if (permission == Permission.READ_APPOINTMENTS) {
                    region.setMinWidth(900);
                } else if (permission != null) {
                    region.setMinWidth(720);
                }
            }

            ScrollPane workspace = new ScrollPane(content);
            workspace.getStyleClass().add("dashboard-workspace");
            workspace.setFitToWidth(true);
            workspace.setFitToHeight(true);
            workspace.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            workspace.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

            dashboardLayout.setLeft(sidebar(user, permission, history));
            dashboardLayout.setCenter(workspace);

            if (scene.getRoot() != dashboardLayout) {
                scene.setRoot(dashboardLayout);
            }
        } catch (SecurityException failure) {
            if (sessionEnded()) {
                showLogin();
            }
            alert(Alert.AlertType.ERROR, message(failure));
        } catch (SQLException failure) {
            alert(Alert.AlertType.ERROR, message(failure));
        }
    }

    private VBox sidebar(UserAccount user, Permission currentSection, boolean history) {
        Label brand = new Label("Hospital\nManagement");
        brand.getStyleClass().add("sidebar-brand");

        Label role = new Label(user.role().toString());
        role.getStyleClass().add("sidebar-role");

        HBox identity = new HBox(9, medicalMark(), brand);
        identity.setAlignment(Pos.CENTER_LEFT);
        VBox menu = new VBox(8, identity, role);
        menu.getStyleClass().add("dashboard-sidebar");
        menu.setMinWidth(190);
        menu.setPrefWidth(190);
        menu.setMaxWidth(190);

        menu.getChildren().add(
                sidebarButton("Dashboard", currentSection == null, this::showDashboard)
        );

        if (MANAGE_USERS.allows(user.role())) {
            menu.getChildren().add(sidebarButton(
                    "Manage Users", currentSection == MANAGE_USERS, this::showUsers));
        }

        if (Permission.READ_PATIENTS.allows(user.role())) {
            menu.getChildren().add(sidebarButton(
                    "Manage Patients",
                    currentSection == Permission.READ_PATIENTS,
                    this::showPatients));
        }

        if (user.role() == Role.DOCTOR && user.doctorId() != null) {
            menu.getChildren().addAll(
                    sidebarButton("My Appointments", currentSection == Permission.READ_APPOINTMENTS,
                            this::showMyAppointments),
                    sidebarButton("Medical Records", !history
                                    && (currentSection == Permission.READ_MEDICAL_RECORDS
                                    || currentSection == Permission.WRITE_MEDICAL_RECORDS),
                            this::showMedicalRecords),
                    sidebarButton("Patient History", history, this::showPatientHistory));
        } else if (user.role() != Role.DOCTOR && Permission.READ_APPOINTMENTS.allows(user.role())) {
            menu.getChildren().add(sidebarButton(
                    "Appointments", currentSection == Permission.READ_APPOINTMENTS, this::showAppointments));
        }
        if (Permission.READ_DOCTORS.allows(user.role())) {
            menu.getChildren().add(sidebarButton("Doctors", currentSection == Permission.READ_DOCTORS,
                    this::showDoctors));
        }
        if (user.role() == Role.ADMINISTRATOR) {
            menu.getChildren().add(
                    sidebarButton(
                            "Medical Records",
                            !history && currentSection == Permission.READ_MEDICAL_RECORDS,
                            this::showMedicalRecords
                    )
            );
        }

        if (Permission.READ_DEPARTMENTS.allows(user.role())) {
            menu.getChildren().add(sidebarButton("Departments", currentSection == Permission.READ_DEPARTMENTS,
                    this::showDepartments));
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button logout = sidebarButton("Log Out", false, this::showLogin);
        logout.getStyleClass().add("sidebar-logout");
        menu.getChildren().addAll(spacer, logout);
        return menu;
    }

    private Button sidebarButton(String text, boolean selected, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("sidebar-button");
        button.setAlignment(Pos.CENTER_LEFT);
        button.setWrapText(true);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> action.run());

        if (selected) {
            button.getStyleClass().add("sidebar-selected");
        }

        return button;
    }


    private static StackPane medicalMark() {
        ImageView icon = new ImageView(HOSPITAL_LOGO);
        icon.setViewport(new Rectangle2D(
                HOSPITAL_LOGO.getWidth() * 0.15, HOSPITAL_LOGO.getHeight() * 0.15,
                HOSPITAL_LOGO.getWidth() * 0.70, HOSPITAL_LOGO.getHeight() * 0.70));
        icon.setFitWidth(28);
        icon.setFitHeight(28);
        icon.setPreserveRatio(true);
        StackPane badge = new StackPane(icon);
        badge.getStyleClass().add("medical-mark");
        badge.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return badge;
    }

    private static Button shortcut(String title, String description, Runnable action) {
        Label label = new Label(title);
        label.getStyleClass().add("shortcut-title");
        Label detail = new Label(description);
        detail.getStyleClass().add("muted-text");
        Button button = new Button();
        button.setAccessibleText(title);
        button.setGraphic(new VBox(7, label, detail));
        button.getStyleClass().add("shortcut");
        button.setOnAction(event -> action.run());
        return button;
    }

    public static void styleDialog(javafx.scene.control.Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(
                Navigator.class.getResource("/hospital/app.css").toExternalForm());
    }

    private boolean sessionEnded() {
        try {
            session.requireSignedIn();
            return false;
        } catch (SecurityException failure) {
            return true;
        } catch (SQLException failure) {
            return false;
        }
    }

    void alert(Alert.AlertType type, String text) {
        Alert alert = new Alert(type, text);
        styleDialog(alert);
        alert.initOwner(stage);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    static Label heading(String text) {
        Label heading = new Label(text);
        heading.getStyleClass().add("heading");
        return heading;
    }

    static String message(Exception error) {
        if (error instanceof SQLException sql) {
            return switch (sql.getErrorCode()) {
                case 1062 -> sql.getMessage().contains("uq_users_doctor")
                        ? "This doctor already has a linked account."
                        : "This username is already in use.";
                case 1452 -> "The selected doctor no longer exists. Choose another doctor.";
                case 1044, 1045 -> "Database access was denied. Check the database username and password.";
                case 1049 -> "HospitalDB was not found. Import the provided SQL scripts.";
                case 1054, 1146 -> "The database schema is incomplete. Check the SQL setup steps.";
                default -> sql.getMessage() != null && sql.getMessage().startsWith("Set HOSPITAL_")
                        ? sql.getMessage() : "Database operation failed. Check the connection and SQL setup.";
            };
        }
        return error.getMessage();
    }
}
