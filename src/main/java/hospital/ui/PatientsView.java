
package hospital.ui;

import hospital.auth.Permission;
import hospital.auth.Session;
import hospital.model.Patient;
import hospital.service.PatientService;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class PatientsView extends BorderPane {

    private final PatientService service;
    private final TableView<Patient> table = new TableView<>();
    private final TextField searchField = new TextField();

    public PatientsView(Session session) throws SQLException {

        this.service = new PatientService(session);

        setPadding(new Insets(20));

        Label title = new Label("Patient Management");
        title.setStyle(
                "-fx-font-size: 24px; -fx-font-weight: bold;"
        );

        searchField.setPromptText(
                "Name, ID, phone, gender or blood type"
        );
        searchField.setPrefWidth(280);

        Button searchButton = new Button("Search");
        Button refreshButton = new Button("Refresh");
        Button addButton = new Button("Add Patient");
        addButton.getStyleClass().add("primary-action");
        Button editButton = new Button("Edit Patient");
        Button deleteButton = new Button("Delete Patient");
        deleteButton.getStyleClass().add("danger-action");

        // Role-based permissions
        var role = session.requireSignedIn().role();

        boolean canWrite =
                Permission.WRITE_PATIENTS.allows(role);

        boolean canDelete =
                Permission.DELETE_PATIENTS.allows(role);

        addButton.setVisible(canWrite);
        addButton.setManaged(canWrite);

        editButton.setVisible(canWrite);
        editButton.setManaged(canWrite);

        deleteButton.setVisible(canDelete);
        deleteButton.setManaged(canDelete);

        FlowPane actions = new FlowPane(8, 8);
        actions.getChildren().addAll(
                searchField,
                searchButton,
                refreshButton,
                addButton,
                editButton,
                deleteButton
        );

        VBox header = new VBox(15, title, actions);
        header.setPadding(new Insets(0, 0, 15, 0));

        setTop(header);

        configureTable();
        setCenter(table);

        searchButton.setOnAction(e -> searchPatients());
        searchField.setOnAction(e -> searchPatients());
        refreshButton.setOnAction(e -> loadPatients());
        addButton.setOnAction(e -> addPatient());
        editButton.setOnAction(e -> editPatient());
        deleteButton.setOnAction(e -> deletePatient());

        loadPatients();
    }

    // Configure patients table
    private void configureTable() {

        addColumn("ID", Patient::getPatientId);
        addColumn("First Name", Patient::getFirstName);
        addColumn("Last Name", Patient::getLastName);
        addColumn("Date of Birth", Patient::getDateOfBirth);
        addColumn("Gender", Patient::getGender);
        addColumn("Phone", Patient::getPhone);
        addColumn("Email", Patient::getEmail);
        addColumn("Address", Patient::getAddress);
        addColumn("Blood Type", Patient::getBloodType);

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setPlaceholder(
                new Label("No patients found.")
        );
    }

    private <T> void addColumn(
            String title,
            java.util.function.Function<Patient, T> getter) {

        TableColumn<Patient, T> column =
                new TableColumn<>(title);

        column.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(
                        getter.apply(data.getValue())
                )
        );

        table.getColumns().add(column);
    }

    // Load all patients
    private void loadPatients() {

        try {
            List<Patient> patients =
                    service.getAllPatients();

            table.getItems().setAll(patients);

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // Search patients
    private void searchPatients() {

        try {
            List<Patient> patients =
                    service.searchPatients(
                            searchField.getText()
                    );

            table.getItems().setAll(patients);

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // Add patient
    private void addPatient() {

        Optional<Patient> result =
                showPatientDialog(null);

        if (result.isPresent()) {
            showInfo("Patient added successfully.");
            loadPatients();
        }
    }

    // Edit patient
    private void editPatient() {

        Patient selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showError("Select a patient first.");
            return;
        }

        Optional<Patient> result =
                showPatientDialog(selected);

        if (result.isPresent()) {
            showInfo("Patient updated successfully.");
            loadPatients();
        }
    }

    // Delete patient
    private void deletePatient() {

        Patient selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showError("Select a patient first.");
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete patient " +
                        selected.getFirstName() + " " +
                        selected.getLastName() + "?",
                ButtonType.YES,
                ButtonType.NO
        );
        Navigator.styleDialog(confirmation);

        confirmation.setTitle("Confirm deletion");
        confirmation.setHeaderText("Delete Patient");

        Optional<ButtonType> answer =
                confirmation.showAndWait();

        if (answer.isEmpty() ||
                answer.get() != ButtonType.YES) {
            return;
        }

        try {
            boolean deleted =
                    service.deletePatient(
                            selected.getPatientId()
                    );

            if (deleted) {
                showInfo("Patient deleted successfully.");
                loadPatients();
            } else {
                showError("Patient was not found.");
            }

        } catch (Exception ex) {
            showError(
                    "Could not delete patient. " +
                            "Check permissions or related records.\n" +
                            ex.getMessage()
            );
        }
    }

    // Add/Edit patient dialog
    private Optional<Patient> showPatientDialog(
            Patient existing) {

        boolean editing = existing != null;

        Dialog<Patient> dialog = new Dialog<>();
        Navigator.styleDialog(dialog);

        dialog.setTitle(
                editing ? "Edit Patient" : "Add Patient"
        );

        dialog.setHeaderText(
                editing
                        ? "Update patient information"
                        : "Enter patient information"
        );

        ButtonType saveButton = new ButtonType(
                "Save",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes()
                .addAll(saveButton, ButtonType.CANCEL);

        TextField firstName = new TextField();
        TextField lastName = new TextField();
        DatePicker birthDate = new DatePicker();

        ComboBox<String> gender = new ComboBox<>();
        gender.getItems().addAll("Male", "Female");

        TextField phone = new TextField();
        TextField email = new TextField();
        TextField address = new TextField();

        ComboBox<String> bloodType = new ComboBox<>();

        bloodType.getItems().addAll(
                "A+", "A-", "B+", "B-",
                "AB+", "AB-", "O+", "O-"
        );

        bloodType.setEditable(false);

        phone.setPromptText("059-123-4567");
        email.setPromptText("example@gmail.com");

        // Automatically add phone dashes when focus is lost
        phone.focusedProperty().addListener(
                (observable, oldValue, newValue) -> {

                    if (!newValue) {
                        phone.setText(
                                formatPhoneForDisplay(phone.getText())
                        );
                    }
                }
        );

        if (editing) {
            firstName.setText(existing.getFirstName());
            lastName.setText(existing.getLastName());
            birthDate.setValue(existing.getDateOfBirth());
            gender.setValue(existing.getGender());
            phone.setText(existing.getPhone());
            email.setText(existing.getEmail());
            address.setText(existing.getAddress());
            bloodType.setValue(existing.getBloodType());
        }

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(15));

        form.addRow(0, new Label("First Name:"), firstName);
        form.addRow(1, new Label("Last Name:"), lastName);
        form.addRow(2, new Label("Date of Birth:"), birthDate);
        form.addRow(3, new Label("Gender:"), gender);
        form.addRow(4, new Label("Phone:"), phone);
        form.addRow(5, new Label("Email:"), email);
        form.addRow(6, new Label("Address:"), address);
        form.addRow(7, new Label("Blood Type:"), bloodType);

        dialog.getDialogPane().setContent(form);

        Button save = (Button) dialog.getDialogPane()
                .lookupButton(saveButton);

        // Validate and save before closing the dialog
        save.addEventFilter(ActionEvent.ACTION, event -> {

            String first = firstName.getText().trim();
            String last = lastName.getText().trim();
            String phoneValue = phone.getText().trim();
            String emailValue = email.getText().trim();
            String addressValue = address.getText().trim();

            String error = null;

            if (first.isEmpty() || last.isEmpty()) {

                error = "First name and last name are required.";

            } else if (first.length() > 50 ||
                    last.length() > 50) {

                error = "Names cannot exceed 50 characters.";

            } else if (birthDate.getValue() == null) {

                error = "Please select date of birth.";

            } else if (birthDate.getValue()
                    .isAfter(LocalDate.now())) {

                error = "Date of birth cannot be in the future.";

            } else if (gender.getValue() == null) {

                error = "Please select gender.";

            } else if (bloodType.getValue() == null) {

                error = "Please select blood type.";

            } else if (!phoneValue.isEmpty() &&
                    !phoneValue.replace("-", "")
                            .matches("^(059|056)[0-9]{7}$")) {

                error = "Phone must contain 10 digits and start with 059 or 056.";

            } else if (emailValue.isEmpty()) {
                error = "Email is required.";
            } else if (emailValue.length() > 120) {
                error = "Email cannot exceed 120 characters.";
            }else if (!emailValue.matches(
                    "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
            )) {

                error = "Please enter a valid email address.";

            } else if (addressValue.length() > 255) {

                error = "Address cannot exceed 255 characters.";
            }

            // Keep dialog open if input is invalid
            if (error != null) {
                event.consume();
                showError(error);
                return;
            }

            // Prepare the patient using formatted phone
            Patient patient = new Patient(
                    editing ? existing.getPatientId() : 0,
                    first,
                    last,
                    birthDate.getValue(),
                    gender.getValue(),
                    formatPhone(phoneValue),
                    emptyToNull(emailValue),
                    emptyToNull(addressValue),
                    bloodType.getValue()
            );

            // Save before the dialog closes
            try {

                if (editing) {

                    boolean updated =
                            service.updatePatient(patient);

                    if (!updated) {
                        event.consume();
                        showError("Patient was not found.");
                        return;
                    }

                } else {
                    service.addPatient(patient);
                }

            } catch (Exception ex) {

                event.consume();

                String message = ex.getMessage();

                if (message != null &&
                        message.toLowerCase().contains("duplicate") &&
                        message.toLowerCase().contains("email")) {

                    showError(
                            "This email already exists. Please use another email."
                    );

                } else {
                    showError(
                            message == null
                                    ? "Could not save patient."
                                    : message
                    );
                }
            }
        });

        dialog.setResultConverter(button -> {

            if (button != saveButton) {
                return null;
            }

            int id = editing
                    ? existing.getPatientId()
                    : 0;

            return new Patient(
                    id,
                    firstName.getText().trim(),
                    lastName.getText().trim(),
                    birthDate.getValue(),
                    gender.getValue(),
                    formatPhone(phone.getText()),
                    emptyToNull(email.getText()),
                    emptyToNull(address.getText()),
                    bloodType.getValue()
            );
        });

        return dialog.showAndWait();
    }

    // Format valid phone numbers with dashes
    private String formatPhone(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String digits = value.trim().replace("-", "");

        if (digits.matches("^(059|056)[0-9]{7}$")) {

            return digits.substring(0, 3) + "-" +
                    digits.substring(3, 6) + "-" +
                    digits.substring(6);
        }

        return value.trim();
    }

    // Format the phone field for display
    private String formatPhoneForDisplay(String value) {

        String formatted = formatPhone(value);

        return formatted == null ? "" : formatted;
    }

    // Convert empty optional fields to null
    private String emptyToNull(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private void showInfo(String message) {

        Alert alert = new Alert(
                Alert.AlertType.INFORMATION,
                message,
                ButtonType.OK
        );
        Navigator.styleDialog(alert);

        alert.showAndWait();
    }
    private void showError(String message) {

        Alert alert = new Alert(
                Alert.AlertType.ERROR,
                message == null
                        ? "Unexpected error."
                        : message,
                ButtonType.OK
        );
        Navigator.styleDialog(alert);

        alert.showAndWait();
    }
}