package hospital.medical;

import hospital.doctor.DoctorAppointment;
import hospital.doctor.DoctorAppointmentRepository;
import java.util.ArrayList;
import java.util.List;

import hospital.doctor.DoctorAppointment;
import hospital.doctor.DoctorAppointmentRepository;
import java.util.ArrayList;
import java.util.List;

import hospital.auth.Permission;
import hospital.auth.Role;
import hospital.auth.UserAccount;
import hospital.ui.Navigator;

import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;

public class MedicalRecordsView {

    private final Navigator navigator;
    private final UserAccount user;

    private final MedicalRecordRepository repository =
            new MedicalRecordRepository();

    private final TableView<MedicalRecord> table =
            new TableView<>();

    public MedicalRecordsView(Navigator navigator,
                              UserAccount user) {
        this.navigator = navigator;
        this.user = user;
    }

    public Parent create() throws SQLException {

        if (!Permission.READ_MEDICAL_RECORDS.allows(user.role())) {
            throw new SecurityException("You do not have permission to view medical records.");
        }
        boolean readOnly = user.role() == Role.ADMINISTRATOR;
        if (!readOnly && user.doctorId() == null) {
            throw new SecurityException(
                    "No doctor is linked to this account.");
        }

        Label title = new Label("Medical Records");
        title.getStyleClass().add("heading");

        Label doctorName =
                new Label(readOnly ? "Read-only access" : "Doctor: " + user.fullName());

        TextField search = new TextField();
        search.setPromptText("Search by patient or diagnosis...");
        search.setPrefWidth(300);

        TableColumn<MedicalRecord, Integer> idColumn =
                new TableColumn<>("Record ID");

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("recordId"));

        TableColumn<MedicalRecord, String> patientColumn =
                new TableColumn<>("Patient Name");

        patientColumn.setCellValueFactory(
                new PropertyValueFactory<>("patientName"));

        TableColumn<MedicalRecord, Integer> appointmentColumn =
                new TableColumn<>("Appointment ID");

        appointmentColumn.setCellValueFactory(
                new PropertyValueFactory<>("appointmentId"));

        TableColumn<MedicalRecord, LocalDate> dateColumn =
                new TableColumn<>("Record Date");

        dateColumn.setCellValueFactory(
                new PropertyValueFactory<>("recordDate"));

        TableColumn<MedicalRecord, String> symptomsColumn =
                new TableColumn<>("Symptoms");

        symptomsColumn.setCellValueFactory(
                new PropertyValueFactory<>("symptoms"));

        TableColumn<MedicalRecord, String> diagnosisColumn =
                new TableColumn<>("Diagnosis");

        diagnosisColumn.setCellValueFactory(
                new PropertyValueFactory<>("diagnosis"));

        TableColumn<MedicalRecord, String> treatmentColumn =
                new TableColumn<>("Treatment");

        treatmentColumn.setCellValueFactory(
                new PropertyValueFactory<>("treatment"));

        TableColumn<MedicalRecord, String> notesColumn =
                new TableColumn<>("Notes");

        notesColumn.setCellValueFactory(
                new PropertyValueFactory<>("notes"));

        table.getColumns().addAll(
                idColumn,
                patientColumn,
                appointmentColumn,
                dateColumn,
                symptomsColumn,
                diagnosisColumn,
                treatmentColumn,
                notesColumn
        );

        table.setColumnResizePolicy(
                TableView.UNCONSTRAINED_RESIZE_POLICY);

        idColumn.setPrefWidth(85);
        patientColumn.setPrefWidth(150);
        appointmentColumn.setPrefWidth(120);
        dateColumn.setPrefWidth(110);
        symptomsColumn.setPrefWidth(160);
        diagnosisColumn.setPrefWidth(160);
        treatmentColumn.setPrefWidth(200);
        notesColumn.setPrefWidth(250);

        table.setPlaceholder(
                new Label("No medical records found."));

        FilteredList<MedicalRecord> filteredRecords =
                new FilteredList<>(
                        FXCollections.observableArrayList(
                                readOnly ? repository.findAll() : repository.findByDoctorId(user.doctorId())),
                        record -> true
                );

        search.textProperty().addListener(
                (observable, oldValue, newValue) -> {

                    String keyword = newValue.trim()
                            .toLowerCase(Locale.ROOT);

                    filteredRecords.setPredicate(record ->
                            keyword.isEmpty()
                                    || matches(record.getPatientName(), keyword)
                                    || matches(record.getDiagnosis(), keyword)
                                    || matches(record.getSymptoms(), keyword)
                                    || String.valueOf(record.getRecordId())
                                    .contains(keyword)
                    );
                });

        table.setItems(filteredRecords);

        Button back = new Button("Back to Dashboard");
        back.setOnAction(event -> navigator.showDashboard());

        Button refresh = new Button("Refresh");

        refresh.setOnAction(event -> navigator.showProtected(
                Permission.READ_MEDICAL_RECORDS,
                currentUser -> new MedicalRecordsView(
                        navigator, currentUser).create()
        ));

        HBox buttons = new HBox(10, back, refresh, search);
        if (Permission.WRITE_MEDICAL_RECORDS.allows(user.role())) {
            Button add = new Button("Add Record");
            Button edit = new Button("Edit Record");
            edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

            add.setOnAction(event -> navigator.showProtected(
                    Permission.WRITE_MEDICAL_RECORDS,
                    currentUser -> {
                        addRecord(currentUser);
                        return new MedicalRecordsView(navigator, currentUser).create();
                    }));
            edit.setOnAction(event -> navigator.showProtected(
                    Permission.WRITE_MEDICAL_RECORDS,
                    currentUser -> {
                        editRecord(currentUser);
                        return new MedicalRecordsView(navigator, currentUser).create();
                    }));
            buttons.getChildren().addAll(2, List.of(add, edit));
        }

        VBox page = new VBox(
                15, title, doctorName, buttons, table);

        page.setPadding(new Insets(25));
        page.getStyleClass().add("page");

        VBox.setVgrow(table, Priority.ALWAYS);

        return page;
    }
    private void addRecord(UserAccount currentUser)
            throws SQLException {

        if (currentUser.doctorId() == null) {
            throw new SecurityException(
                    "No doctor is linked to this account.");
        }

        int doctorId = currentUser.doctorId();

        DoctorAppointmentRepository appointmentRepository =
                new DoctorAppointmentRepository();

        List<DoctorAppointment> appointments =
                appointmentRepository.findByDoctorId(doctorId);

        List<DoctorAppointment> available = new ArrayList<>();

        for (DoctorAppointment appointment : appointments) {

            if (!repository.appointmentHasRecord(
                    appointment.getAppointmentId(), doctorId)) {

                available.add(appointment);
            }
        }

        if (available.isEmpty()) {
            showMessage(Alert.AlertType.INFORMATION,
                    "No appointments available for a new record.");
            return;
        }

        List<String> choices = new ArrayList<>();

        for (DoctorAppointment appointment : available) {

            choices.add(
                    appointment.getAppointmentId()
                            + " - "
                            + appointment.getPatientName()
                            + " - "
                            + appointment.getAppointmentDate()
            );
        }

        ChoiceDialog<String> choiceDialog =
                new ChoiceDialog<>(choices.get(0), choices);

        Navigator.styleDialog(choiceDialog);
        choiceDialog.setTitle("Select Appointment");
        choiceDialog.setHeaderText("Choose an appointment");
        choiceDialog.setContentText("Appointment:");

        String selected = choiceDialog.showAndWait()
                .orElse(null);

        if (selected == null) {
            return;
        }

        DoctorAppointment appointment =
                available.get(choices.indexOf(selected));

        MedicalRecordForm.FormData data =
                MedicalRecordForm.show(null);

        if (data == null) {
            return;
        }

        if (data.diagnosis() == null
                || data.diagnosis().isBlank()) {

            showMessage(Alert.AlertType.WARNING,
                    "Diagnosis cannot be empty.");
            return;
        }

        boolean success = repository.insert(
                appointment.getPatientId(),
                doctorId,
                appointment.getAppointmentId(),
                data.recordDate(),
                data.symptoms(),
                data.diagnosis(),
                data.treatment(),
                data.notes()
        );

        if (success) {
            showMessage(Alert.AlertType.INFORMATION,
                    "Medical record added successfully.");
        } else {
            showMessage(Alert.AlertType.ERROR,
                    "Unable to add medical record.");
        }
    }

    private void editRecord(UserAccount currentUser)
            throws SQLException {

        if (currentUser.doctorId() == null) {
            throw new SecurityException(
                    "No doctor is linked to this account.");
        }

        MedicalRecord selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage(Alert.AlertType.WARNING,
                    "Please select a medical record.");
            return;
        }

        if (selected.getDoctorId() != currentUser.doctorId()) {
            throw new SecurityException(
                    "You cannot edit another doctor's record.");
        }

        MedicalRecordForm.FormData data =
                MedicalRecordForm.show(selected);

        if (data == null) {
            return;
        }

        if (data.diagnosis() == null
                || data.diagnosis().isBlank()) {

            showMessage(Alert.AlertType.WARNING,
                    "Diagnosis cannot be empty.");
            return;
        }

        boolean success = repository.update(
                selected.getRecordId(),
                currentUser.doctorId(),
                data.recordDate(),
                data.symptoms(),
                data.diagnosis(),
                data.treatment(),
                data.notes()
        );

        if (success) {
            showMessage(Alert.AlertType.INFORMATION,
                    "Medical record updated successfully.");
        } else {
            showMessage(Alert.AlertType.ERROR,
                    "No record was updated.");
        }
    }
    private void showMessage(Alert.AlertType type,
                             String message) {

        Alert alert = new Alert(type);
        Navigator.styleDialog(alert);
        alert.setTitle("Medical Records");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private boolean matches(String value, String keyword) {
        return value != null &&
                value.toLowerCase(Locale.ROOT).contains(keyword);
    }
}