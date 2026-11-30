package hospital.ui;

import hospital.doctor.DoctorDashboard;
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
import javafx.scene.layout.HBox;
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
        showProtected(null, this::dashboard);
    }

    public void showUsers() {
        showProtected(MANAGE_USERS, user -> new UsersView(stage, accounts, this).create());
    }

    public void showProtected(Permission permission, ProtectedView view) {
        try {
            UserAccount user = permission == null ? session.requireSignedIn() : session.require(permission);
            scene.setRoot(view.create(user));
        } catch (SecurityException failure) {
            if (sessionEnded()) {
                showLogin();
            }
            alert(Alert.AlertType.ERROR, message(failure));
        } catch (SQLException failure) {
            alert(Alert.AlertType.ERROR, message(failure));
        }
    }

    private Parent dashboard(UserAccount user) {
        // Member 2 replaces this body with the team's dashboard and keeps the same session.
        if (Permission.READ_MEDICAL_RECORDS.allows(user.role())
                && user.doctorId() != null) {
            return new DoctorDashboard(this, user).create();
        }
        Button users = new Button("Manage users");
        users.setOnAction(event -> showUsers());
        Button logout = new Button("Log out");
        logout.setOnAction(event -> showLogin());
        HBox actions = new HBox(10);
        if (MANAGE_USERS.allows(user.role())) {
            actions.getChildren().add(users);
        }
        actions.getChildren().add(logout);
        VBox page = new VBox(12, heading("Welcome, " + user.fullName()),
                new Label(user.role().toString()), actions);
        page.setAlignment(Pos.CENTER_LEFT);
        page.getStyleClass().add("page");
        return page;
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
