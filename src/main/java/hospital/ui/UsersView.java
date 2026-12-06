package hospital.ui;

import hospital.auth.AccountService;
import hospital.auth.AccountService.DoctorChoice;
import hospital.auth.Role;
import hospital.auth.UserAccount;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

final class UsersView {
    @FunctionalInterface
    private interface SaveAction {
        void save() throws SQLException;
    }

    private final Stage stage;
    private final AccountService accounts;
    private final Navigator navigation;
    private final TableView<UserAccount> table = new TableView<>();
    private final Label feedback = new Label();

    UsersView(Stage stage, AccountService accounts, Navigator navigation) {
        this.stage = stage;
        this.accounts = accounts;
        this.navigation = navigation;
    }

    Parent create() throws SQLException {
        column("ID", 45, user -> Integer.toString(user.id()));
        column("Username", 120, UserAccount::username);
        column("Full name", 170, UserAccount::fullName);
        column("Role", 125, user -> user.role().toString());
        column("Status", 85, user -> user.active() ? "Active" : "Inactive");
        column("Doctor ID", 85, user -> Objects.toString(user.doctorId(), "—"));
        column("Created", 145, user -> user.createdAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No user accounts."));
        VBox.setVgrow(table, Priority.ALWAYS);
        reload();

        Button back = button("Dashboard", navigation::showDashboard);
        Button logout = button("Log out", navigation::showLogin);
        Button create = button("Create account", () -> execute(() -> editAccount(null)));
        create.getStyleClass().add("primary-action");
        Button role = button("Assign role", () -> execute(() -> editAccount(selected())));
        Button reset = button("Reset password", () -> resetPassword(selected()));
        Button active = button("Activate / deactivate", () -> changeActive(selected()));
        Button refresh = button("Refresh", () -> execute(this::reload));
        var selection = table.getSelectionModel().selectedItemProperty();
        for (Button action : List.of(role, reset, active)) {
            action.disableProperty().bind(selection.isNull());
        }

        VBox page = new VBox(12, new HBox(8, back, logout), Navigator.heading("User accounts"),
                new HBox(8, create, role, active, reset, refresh), table, feedback);
        page.getStyleClass().add("page");
        return page;
    }

    private void editAccount(UserAccount target) throws SQLException {
        List<DoctorChoice> doctors = accounts.listDoctorChoices();
        ComboBox<Role> role = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
        ComboBox<DoctorChoice> doctor = new ComboBox<>(FXCollections.observableArrayList(doctors));
        TextField username = new TextField();
        TextField fullName = new TextField();
        PasswordField password = new PasswordField();
        GridPane form = form();
        if (target == null) {
            row(form, 0, "Username *", username);
            row(form, 1, "Full name *", fullName);
            row(form, 2, "Password *", password);
            role.setValue(Role.RECEPTIONIST);
        } else {
            role.setValue(target.role());
            doctors.stream().filter(choice -> Objects.equals(choice.id(), target.doctorId()))
                    .findFirst().ifPresent(doctor::setValue);
        }
        row(form, 3, "Role *", role);
        row(form, 4, "Doctor record (required for Doctor)", doctor);
        doctor.disableProperty().bind(role.valueProperty().isNotEqualTo(Role.DOCTOR));
        String title = target == null ? "Create account" : "Assign role for " + target.username();
        dialog(title, form, () -> {
            Integer doctorId = role.getValue() == Role.DOCTOR && doctor.getValue() != null
                    ? doctor.getValue().id() : null;
            if (target == null) {
                accounts.create(username.getText(), fullName.getText(), password.getText(), role.getValue(), doctorId);
            } else {
                accounts.setRole(target.id(), role.getValue(), doctorId);
            }
        }, target == null ? "Account created." : "Role and doctor link updated.");
        password.clear();
    }

    private void resetPassword(UserAccount target) {
        PasswordField password = new PasswordField();
        GridPane form = form();
        row(form, 0, "New password *", password);
        dialog("Reset password for " + target.username(), form,
                () -> accounts.resetPassword(target.id(), password.getText()), "Password reset.");
        password.clear();
    }

    private void changeActive(UserAccount target) {
        String action = target.active() ? "Deactivate" : "Activate";
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                action + " account " + target.username() + "?", ButtonType.OK, ButtonType.CANCEL);
        Navigator.styleDialog(confirmation);
        confirmation.initOwner(stage);
        confirmation.setHeaderText(null);
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            execute(() -> {
                accounts.setActive(target.id(), !target.active());
                refreshAfterSave("Account status updated.");
            });
        }
    }

    private void dialog(String title, GridPane form, SaveAction save, String success) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle(title);
        Label error = new Label();
        error.setWrapText(true);
        error.getStyleClass().add("error");
        Navigator.styleDialog(dialog);
        dialog.getDialogPane().setContent(new VBox(8, form, error));
        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(saveButton).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                save.save();
            } catch (SQLException | IllegalArgumentException | SecurityException failure) {
                error.setText(Navigator.message(failure));
                event.consume();
            }
        });
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == saveButton) {
            refreshAfterSave(success);
        }
    }

    private void refreshAfterSave(String success) {
        feedback.setText(success);
        execute(this::reload);
    }

    private void reload() throws SQLException {
        table.getItems().setAll(accounts.listUsers());
    }

    private UserAccount selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void execute(SaveAction action) {
        try {
            action.save();
        } catch (SQLException | IllegalArgumentException | SecurityException failure) {
            navigation.alert(Alert.AlertType.ERROR, Navigator.message(failure));
        }
    }

    private void column(String label, double width, Function<UserAccount, String> value) {
        TableColumn<UserAccount, String> column = new TableColumn<>(label);
        column.setPrefWidth(width);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        table.getColumns().add(column);
    }

    private static Button button(String title, Runnable action) {
        Button button = new Button(title);
        button.setOnAction(event -> action.run());
        return button;
    }

    private static GridPane form() {
        GridPane form = new GridPane();
        form.setPadding(new Insets(12));
        form.setHgap(12);
        form.setVgap(10);
        return form;
    }

    private static void row(GridPane form, int index, String text, Control field) {
        Label label = new Label(text);
        label.setLabelFor(field);
        form.addRow(index, label, field);
    }
}
