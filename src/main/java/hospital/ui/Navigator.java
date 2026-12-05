package hospital.ui;
import hospital.auth.AccountService;
import hospital.auth.Permission;
import hospital.auth.Session;
import hospital.auth.UserAccount;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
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

    private final Stage stage;
    private final Session session;
    private final AccountService accounts;
    private final Scene scene;
    private final BorderPane dashboardLayout = new BorderPane();

    public Navigator(Stage stage, Session session, AccountService accounts) {
        this.stage = stage;
        this.session = session;
        this.accounts = accounts;
        scene = new Scene(new StackPane(), 960, 540);
        scene.getStylesheets().add(Navigator.class.getResource("/hospital/app.css").toExternalForm());
        stage.setScene(scene);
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
        VBox card = new VBox(10, heading("Hospital Management"), usernameLabel, username,
                passwordLabel, password, signIn, error);
        card.setMaxSize(380, VBox.USE_PREF_SIZE);
        card.getStyleClass().add("login-card");
        scene.setRoot(new StackPane(card));
    }

    public void showDashboard() {
        showProtected(null, user -> {
            Label title = heading("Welcome, " + user.fullName());
            title.setWrapText(true);

            Label role = new Label(user.role().toString());
            role.getStyleClass().add("dashboard-role");

            VBox overview = new VBox(12, title, role);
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

    public void showProtected(Permission permission, ProtectedView view) {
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

            dashboardLayout.setLeft(sidebar(user, permission));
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

    private VBox sidebar(UserAccount user, Permission currentSection) {
        Label brand = new Label("Hospital\nManagement");
        brand.getStyleClass().add("sidebar-brand");

        Label role = new Label(user.role().toString());
        role.getStyleClass().add("sidebar-role");

        VBox menu = new VBox(8, brand, role);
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

        if (Permission.READ_APPOINTMENTS.allows(user.role())) {
            menu.getChildren().add(sidebarButton(
                    "Manage Appointments",
                    currentSection == Permission.READ_APPOINTMENTS,
                    this::showAppointments));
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
