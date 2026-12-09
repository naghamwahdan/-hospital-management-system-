package hospital.ui;

import hospital.DBConnection;
import hospital.auth.AccountService;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;

final class DirectoryView {
    private DirectoryView() {}

    static Parent doctors(AccountService accounts, boolean canManage, Runnable refresh) throws SQLException {
        return directory("Doctors", canManage ? table -> doctorActions(accounts, refresh, table) : null, """
                SELECT d.DoctorID, CONCAT(d.FirstName, ' ', d.LastName), d.Specialization,
                       p.DepartmentName, d.Phone, d.Email
                FROM Doctor d JOIN Department p ON p.DepartmentID = d.DepartmentID
                ORDER BY d.LastName, d.FirstName, d.DoctorID
                """, "ID", "Name", "Specialization", "Department", "Phone", "Email");
    }

    private static HBox doctorActions(AccountService accounts, Runnable refresh, TableView<String[]> table) {
        Button add = new Button("Add Doctor");
        add.getStyleClass().add("primary-action");
        add.setOnAction(event -> doctorForm(accounts, null, refresh));

        Button edit = new Button("Edit Doctor");
        Button delete = new Button("Delete Doctor");
        delete.getStyleClass().add("danger-action");
        var selection = table.getSelectionModel();
        edit.disableProperty().bind(selection.selectedItemProperty().isNull());
        delete.disableProperty().bind(selection.selectedItemProperty().isNull());
        edit.setOnAction(event -> doctorForm(accounts, Integer.valueOf(selection.getSelectedItem()[0]), refresh));
        delete.setOnAction(event -> deleteDoctor(accounts, selection.getSelectedItem(), refresh));
        return new HBox(10, add, edit, delete);
    }

    private static void deleteDoctor(AccountService accounts, String[] row, Runnable refresh) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete " + row[1] + " and their linked login account, if any?",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Delete Doctor");
        Navigator.styleDialog(confirm);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            accounts.deleteDoctor(Integer.parseInt(row[0]));
            refresh.run();
        } catch (SQLException failure) {
            doctorError(failure.getErrorCode() == 1451
                    ? "This doctor cannot be deleted because they have linked records."
                    : "The doctor could not be deleted.");
        } catch (IllegalArgumentException | SecurityException failure) {
            doctorError(failure.getMessage());
        }
    }

    private static void doctorError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        Navigator.styleDialog(alert);
        alert.showAndWait();
    }

    private static void doctorForm(AccountService accounts, Integer doctorId, Runnable refresh) {
        try {
            var profile = doctorId == null ? null : accounts.getDoctor(doctorId);
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle(profile == null ? "Add Doctor" : "Edit Doctor");
            dialog.setHeaderText(profile == null ? "Create a doctor profile and linked login" : "Update doctor details");
            Navigator.styleDialog(dialog);
            ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().setAll(save, ButtonType.CANCEL);

            TextField first = new TextField();
            TextField last = new TextField();
            TextField specialty = new TextField();
            TextField phone = new TextField();
            TextField email = new TextField();
            ComboBox<AccountService.DepartmentChoice> department = new ComboBox<>(
                    FXCollections.observableArrayList(accounts.listDepartmentChoices()));
            TextField username = new TextField();
            PasswordField password = new PasswordField();
            password.setPromptText("At least 12 characters");
            Label error = new Label();
            error.getStyleClass().add("error");
            error.setWrapText(true);
            GridPane form = new GridPane();
            form.setHgap(12);
            form.setVgap(10);
            form.setPadding(new Insets(12));
            form.addRow(0, new Label("First name"), first);
            form.addRow(1, new Label("Last name"), last);
            form.addRow(2, new Label("Specialization"), specialty);
            form.addRow(3, new Label("Department"), department);
            form.addRow(4, new Label("Phone (optional)"), phone);
            form.addRow(5, new Label("Email (optional)"), email);
            if (profile == null) {
                form.addRow(6, new Label("Username"), username);
                form.addRow(7, new Label("Initial password"), password);
            } else {
                first.setText(profile.firstName());
                last.setText(profile.lastName());
                specialty.setText(profile.specialization());
                phone.setText(profile.phone());
                email.setText(profile.email());
                department.getItems().stream().filter(item -> item.id() == profile.departmentId())
                        .findFirst().ifPresent(department::setValue);
            }
            form.add(error, 0, 8, 2, 1);
            dialog.getDialogPane().setContent(form);

            dialog.getDialogPane().lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
                try {
                    var selected = department.getValue();
                    int departmentId = selected == null ? 0 : selected.id();
                    if (doctorId == null) {
                        accounts.createDoctor(first.getText(), last.getText(), specialty.getText(),
                                phone.getText(), email.getText(), departmentId,
                                username.getText(), password.getText());
                    } else {
                        accounts.updateDoctor(doctorId, new AccountService.DoctorProfile(first.getText(),
                                last.getText(), specialty.getText(), phone.getText(), email.getText(), departmentId));
                    }
                } catch (SQLException failure) {
                    error.setText(switch (failure.getErrorCode()) {
                        case 1062 -> "The username or email already exists.";
                        case 1452 -> "The department is unavailable. Reopen the form and select a department.";
                        default -> "Could not save the doctor and account.";
                    });
                    event.consume();
                } catch (IllegalArgumentException | SecurityException failure) {
                    event.consume();
                    Alert alert = new Alert(Alert.AlertType.ERROR, failure.getMessage());
                    alert.initOwner(dialog.getDialogPane().getScene().getWindow());
                    Navigator.styleDialog(alert);
                    alert.showAndWait();
                }
            });
            if (dialog.showAndWait().orElse(ButtonType.CANCEL) == save) {
                refresh.run();
            }
            password.clear();
        } catch (IllegalArgumentException failure) {
            doctorError(failure.getMessage());
        } catch (SQLException | SecurityException failure) {
            var alert = new Alert(Alert.AlertType.ERROR,
                    "Unable to open the doctor form. Check the connection and your permissions.");
            Navigator.styleDialog(alert);
            alert.showAndWait();
        }
    }

    static Parent departments() throws SQLException {
        return directory("Departments", null, """
                SELECT DepartmentID, DepartmentName, Location, Phone
                FROM Department ORDER BY DepartmentName, DepartmentID
                """, "ID", "Name", "Location", "Phone");
    }

    private static VBox directory(String title, java.util.function.Function<TableView<String[]>, HBox> actions,
                                  String sql, String... headers) throws SQLException {
        var rows = FXCollections.<String[]>observableArrayList();
        try (var connection = DBConnection.getConnection();
             var statement = connection.prepareStatement(sql);
             var result = statement.executeQuery()) {
            while (result.next()) {
                String[] row = new String[headers.length];
                for (int column = 0; column < row.length; column++) {
                    row[column] = result.getString(column + 1);
                }
                rows.add(row);
            }
        }

        var filtered = new FilteredList<>(rows);
        TextField search = new TextField();
        search.setPromptText("Search " + title.toLowerCase(Locale.ROOT) + "…");
        search.setAccessibleText("Search " + title);
        search.textProperty().addListener((observable, previous, value) -> {
            String term = value.strip().toLowerCase(Locale.ROOT);
            filtered.setPredicate(row -> term.isEmpty() || Arrays.stream(row)
                    .anyMatch(cell -> cell != null && cell.toLowerCase(Locale.ROOT).contains(term)));
        });

        TableView<String[]> table = new TableView<>(filtered);
        table.setPlaceholder(new Label("No matching results."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        for (int column = 0; column < headers.length; column++) {
            int index = column;
            TableColumn<String[], String> field = new TableColumn<>(headers[index]);
            field.setPrefWidth(index == 0 ? 52 : 145);
            field.setSortable(false);
            field.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue()[index]));
            table.getColumns().add(field);
        }

        VBox page = new VBox(15, Navigator.heading(title), search, table);
        if (actions != null) {
            page.getChildren().add(1, actions.apply(table));
        }
        page.getStyleClass().add("page");
        VBox.setVgrow(table, Priority.ALWAYS);
        return page;
    }
}
