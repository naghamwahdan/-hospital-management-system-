
package hospital.ui;

import hospital.DBConnection;
import hospital.auth.Permission;
import hospital.auth.Session;
import hospital.model.Appointment;
import hospital.service.AppointmentService;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.event.ActionEvent;

import java.sql.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public class AppointmentsView extends BorderPane {

    private final AppointmentService service;
    private final Session session;

    private final TableView<Appointment> table =
            new TableView<>();

    private final TextField searchField = new TextField();

    private record Option(int id, String name) {

        @Override
        public String toString() {
            return name;
        }
    }

    public AppointmentsView(Session session)
            throws SQLException {

        this.session = session;
        this.service = new AppointmentService(session);

        setPadding(new Insets(20));

        Label title = new Label("Appointment Management");
        title.setStyle(
                "-fx-font-size: 24px; -fx-font-weight: bold;"
        );

        searchField.setPromptText(
                "Search by ID, patient, doctor, date (YYYY-MM-DD) or status..."
        );

        Button search = new Button("Search");
        Button refresh = new Button("Refresh");
        Button add = new Button("Add Appointment");
        add.getStyleClass().add("primary-action");
        Button edit = new Button("Edit Appointment");
        Button status = new Button("Change Status");
        Button delete = new Button("Delete Appointment");
        delete.getStyleClass().add("danger-action");

        var role = session.requireSignedIn().role();

        boolean canWrite =
                Permission.WRITE_APPOINTMENTS.allows(role);

        boolean canDelete =
                Permission.DELETE_APPOINTMENTS.allows(role);

        add.setVisible(canWrite);
        add.setManaged(canWrite);

        edit.setVisible(canWrite);
        edit.setManaged(canWrite);

        status.setVisible(canWrite);
        status.setManaged(canWrite);

        delete.setVisible(canDelete);
        delete.setManaged(canDelete);

        FlowPane actions = new FlowPane(8, 8);
        actions.getChildren().addAll(
                searchField,
                search,
                refresh,
                add,
                edit,
                status,
                delete
        );

        VBox header = new VBox(15, title, actions);
        header.setPadding(new Insets(0, 0, 15, 0));

        setTop(header);

        configureTable();
        setCenter(table);

        search.setOnAction(e -> searchAppointments());

        searchField.setOnAction(
                e -> searchAppointments()
        );

        refresh.setOnAction(e -> loadAppointments());
        add.setOnAction(e -> addAppointment());
        edit.setOnAction(e -> editAppointment());
        status.setOnAction(e -> changeStatus());
        delete.setOnAction(e -> deleteAppointment());

        loadAppointments();
    }

    // Configure appointments table
    private void configureTable() {

        addColumn("ID", Appointment::getAppointmentId);

        addColumn("Patient ID", Appointment::getPatientId);

        addColumn("Patient Name", Appointment::getPatientName);

        addColumn("Doctor ID", Appointment::getDoctorId);

        addColumn("Doctor Name", Appointment::getDoctorName);

        addColumn("Date & Time", Appointment::getAppointmentDate);

        addColumn("Reason", Appointment::getReason);

        TableColumn<Appointment, String> status = new TableColumn<>("Status");
        status.setPrefWidth(112);
        status.setCellValueFactory(row -> new javafx.beans.property.ReadOnlyStringWrapper(
                row.getValue().getStatus()));
        status.setCellFactory(column -> new javafx.scene.control.TableCell<Appointment, String>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }

                badge.setText(item);
                badge.getStyleClass().setAll("label", "status-badge");
                switch (item.toLowerCase(java.util.Locale.ROOT)) {
                    case "completed" -> badge.getStyleClass().add("status-completed");
                    case "cancelled", "canceled" -> badge.getStyleClass().add("status-cancelled");
                    case "pending" -> badge.getStyleClass().add("status-pending");
                    default -> { }
                }
                setGraphic(badge);
            }
        });
        table.getColumns().add(status);

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setPlaceholder(
                new Label("No appointments found.")
        );
    }

    private <T> void addColumn(
            String title,
            Function<Appointment, T> getter) {

        TableColumn<Appointment, T> column =
                new TableColumn<>(title);

        column.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(
                        getter.apply(data.getValue())
                )
        );

        table.getColumns().add(column);
    }

    // Load all appointments
    private void loadAppointments() {

        try {
            table.getItems().setAll(
                    service.getAllAppointments()
            );

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // Search appointments
    private void searchAppointments() {

        try {
            table.getItems().setAll(
                    service.searchAppointments(
                            searchField.getText()
                    )
            );

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // Add appointment
    private void addAppointment() {

        try {
            Appointment appointment =
                    showAppointmentDialog(null);

            // Appointment is already saved
            // inside the dialog Save button
            if (appointment != null) {
                showInfo("Appointment added successfully.");
                loadAppointments();
            }

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // Edit appointment
    private void editAppointment() {

        Appointment selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showError("Select an appointment first.");
            return;
        }

        try {
            Appointment updated =
                    showAppointmentDialog(selected);

            // Appointment is already updated
            // inside the dialog Save button
            if (updated != null) {
                showInfo("Appointment updated successfully.");
                loadAppointments();
            }

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // Change appointment status
    private void changeStatus() {

        Appointment selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showError("Select an appointment first.");
            return;
        }

        ChoiceDialog<String> dialog =
                new ChoiceDialog<>(
                        selected.getStatus(),
                        "Scheduled",
                        "Completed",
                        "Cancelled"
                );

        Navigator.styleDialog(dialog);
        dialog.setTitle("Change Status");
        dialog.setHeaderText("Update appointment status");
        dialog.setContentText("New status:");

        Optional<String> result = dialog.showAndWait();

        if (result.isEmpty()) {
            return;
        }

        try {
            if (service.updateStatus(
                    selected.getAppointmentId(),
                    result.get())) {

                showInfo("Status updated successfully.");
                loadAppointments();

            } else {
                showError("Appointment not found.");
            }

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // Delete appointment
    private void deleteAppointment() {

        Appointment selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showError("Select an appointment first.");
            return;
        }

        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete appointment #" +
                        selected.getAppointmentId() + "?",
                ButtonType.YES,
                ButtonType.NO
        );
        Navigator.styleDialog(confirm);

        confirm.setHeaderText("Confirm deletion");

        if (confirm.showAndWait().orElse(ButtonType.NO)
                != ButtonType.YES) {
            return;
        }

        try {
            if (service.deleteAppointment(
                    selected.getAppointmentId())) {

                showInfo("Appointment deleted successfully.");
                loadAppointments();

            } else {
                showError("Appointment not found.");
            }

        } catch (Exception ex) {
            showError(
                    "Cannot delete appointment. "
                            + "It may have related records.\n"
                            + ex.getMessage()
            );
        }
    }

    // Add / Edit Appointment dialog
    private Appointment showAppointmentDialog(
            Appointment existing) throws SQLException {

        boolean editing = existing != null;

        Dialog<ButtonType> dialog = new Dialog<>();
        Navigator.styleDialog(dialog);

        dialog.setTitle(
                editing
                        ? "Edit Appointment"
                        : "Add Appointment"
        );

        dialog.setHeaderText(
                editing
                        ? "Update appointment information"
                        : "Book a new appointment"
        );

        ButtonType save = new ButtonType(
                "Save",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes()
                .addAll(save, ButtonType.CANCEL);

        // Patient and doctor dropdowns
        ComboBox<Option> patients = new ComboBox<>();
        ComboBox<Option> doctors = new ComboBox<>();

        patients.getItems().setAll(loadOptions(
                """
                SELECT PatientID AS ID,
                       CONCAT(FirstName, ' ', LastName) AS Name
                FROM Patient
                ORDER BY FirstName, LastName
                """
        ));

        doctors.getItems().setAll(loadOptions(
                """
                SELECT DoctorID AS ID,
                       CONCAT(FirstName, ' ', LastName) AS Name
                FROM Doctor
                ORDER BY FirstName, LastName
                """
        ));

        DatePicker date = new DatePicker();

        TextField time = new TextField();
        time.setPromptText("HH:mm (e.g. 10:30)");

        TextField reason = new TextField();

        ComboBox<String> status = new ComboBox<>();
        status.getItems().addAll(
                "Scheduled",
                "Completed",
                "Cancelled"
        );

        status.setValue("Scheduled");

        // Fill fields when editing
        if (editing) {

            patients.getItems().stream()
                    .filter(p ->
                            p.id() == existing.getPatientId()
                    )
                    .findFirst()
                    .ifPresent(patients::setValue);

            doctors.getItems().stream()
                    .filter(d ->
                            d.id() == existing.getDoctorId()
                    )
                    .findFirst()
                    .ifPresent(doctors::setValue);

            date.setValue(
                    existing.getAppointmentDate().toLocalDate()
            );

            time.setText(
                    existing.getAppointmentDate()
                            .toLocalTime().toString()
            );

            reason.setText(existing.getReason());
            status.setValue(existing.getStatus());

        } else {

            date.setValue(LocalDate.now().plusDays(1));
            time.setText("10:00");
        }

        // Form layout
        GridPane form = new GridPane();

        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(15));

        form.addRow(0, new Label("Patient:"), patients);
        form.addRow(1, new Label("Doctor:"), doctors);
        form.addRow(2, new Label("Date:"), date);
        form.addRow(3, new Label("Time:"), time);
        form.addRow(4, new Label("Reason:"), reason);
        form.addRow(5, new Label("Status:"), editing ? status : new Label("Scheduled"));

        dialog.getDialogPane().setContent(form);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(save);

        // Save before closing the dialog
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {

            String error = null;
            LocalDateTime selectedDateTime = null;

            // Validate patient
            if (patients.getValue() == null) {
                error = "Please select a patient.";

                // Validate doctor
            } else if (doctors.getValue() == null) {
                error = "Please select a doctor.";

                // Validate date
            } else if (date.getValue() == null) {
                error = "Please select an appointment date.";

                // Validate time
            } else if (time.getText() == null ||
                    time.getText().isBlank()) {

                error = "Please enter an appointment time.";

            } else {

                try {
                    LocalTime selectedTime =
                            LocalTime.parse(
                                    time.getText().trim()
                            );

                    selectedDateTime = LocalDateTime.of(
                            date.getValue(),
                            selectedTime
                    );

                    // New appointments must be future dates
                    if (!editing &&
                            !selectedDateTime.isAfter(
                                    LocalDateTime.now()
                            )) {

                        error =
                                "New appointments must be in the future.";
                    }

                } catch (Exception ex) {
                    error =
                            "Enter time in HH:mm format, e.g. 10:30.";
                }
            }

            // Validate reason
            if (error == null &&
                    reason.getText().length() > 255) {

                error = "Appointment reason is too long.";
            }

            // Validate status
            if (error == null &&
                    status.getValue() == null) {

                error = "Please select appointment status.";
            }

            // Keep dialog open on validation error
            if (error != null) {

                event.consume();
                showError(error);
                return;
            }

            // Save before dialog closes
            try {

                Appointment appointment =
                        new Appointment(
                                editing
                                        ? existing.getAppointmentId()
                                        : 0,
                                patients.getValue().id(),
                                doctors.getValue().id(),
                                selectedDateTime,
                                reason.getText().trim(),
                                status.getValue()
                        );

                if (editing) {

                    boolean updated =
                            service.updateAppointment(
                                    appointment
                            );

                    if (!updated) {
                        event.consume();
                        showError("Appointment not found.");
                        return;
                    }

                } else {

                    service.addAppointment(appointment);
                }

                // Save succeeded:
                // Allow dialog to close normally

            } catch (Exception ex) {

                // IMPORTANT:
                // Prevent dialog from closing
                // when appointment conflict happens
                event.consume();

                showError(ex.getMessage());
            }
        });

        // Wait for dialog result
        Optional<ButtonType> result = dialog.showAndWait();

        // Cancel or close without saving
        if (result.isEmpty() || result.get() != save) {
            return null;
        }

        // Save already completed successfully
        LocalTime appointmentTime =
                LocalTime.parse(time.getText().trim());

        LocalDateTime dateTime = LocalDateTime.of(
                date.getValue(),
                appointmentTime
        );

        return new Appointment(
                editing ? existing.getAppointmentId() : 0,
                patients.getValue().id(),
                doctors.getValue().id(),
                dateTime,
                reason.getText().trim(),
                status.getValue()
        );
    }

    // Read-only patient and doctor dropdown lookup
    private List<Option> loadOptions(String sql)
            throws SQLException {

        List<Option> options = new java.util.ArrayList<>();

        session.require(Permission.WRITE_APPOINTMENTS);

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                options.add(
                        new Option(
                                rs.getInt("ID"),
                                rs.getString("Name")
                        )
                );
            }
        }

        return options;
    }
    // Information message
    private void showInfo(String message) {
        Alert alert = new Alert(
                Alert.AlertType.INFORMATION,
                message,
                ButtonType.OK
        );
        Navigator.styleDialog(alert);
        alert.showAndWait();
    }
    // Error message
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