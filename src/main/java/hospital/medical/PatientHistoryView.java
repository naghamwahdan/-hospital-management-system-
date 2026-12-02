package hospital.medical;

import hospital.auth.Permission;
import hospital.auth.UserAccount;
import hospital.ui.Navigator;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class PatientHistoryView {

    private final Navigator navigator;
    private final UserAccount user;

    private final MedicalRecordRepository repository =
            new MedicalRecordRepository();

    public PatientHistoryView(Navigator navigator,
                              UserAccount user) {
        this.navigator = navigator;
        this.user = user;
    }

    public Parent create() throws SQLException {

        if (user.doctorId() == null) {
            throw new SecurityException(
                    "No doctor is linked to this account.");
        }

        Label title = new Label("Patient History");
        title.getStyleClass().add("heading");

        Label doctorName =
                new Label("Doctor: " + user.fullName());

        List<MedicalRecord> records =
                repository.findByDoctorId(user.doctorId());

        Map<String, Integer> patients = new TreeMap<>();

        for (MedicalRecord record : records) {

            String name = record.getPatientName()
                    + " (ID: " + record.getPatientId() + ")";

            patients.put(name, record.getPatientId());
        }

        ComboBox<String> patientBox = new ComboBox<>();

        patientBox.setItems(
                FXCollections.observableArrayList(
                        patients.keySet()));

        patientBox.setPromptText("Select a patient");
        patientBox.setPrefWidth(300);

        TableView<MedicalRecord> table = new TableView<>();

        TableColumn<MedicalRecord, Integer> idColumn =
                new TableColumn<>("Record ID");

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("recordId"));

        TableColumn<MedicalRecord, LocalDate> dateColumn =
                new TableColumn<>("Date");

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
                dateColumn,
                symptomsColumn,
                diagnosisColumn,
                treatmentColumn,
                notesColumn
        );

        idColumn.setPrefWidth(80);
        dateColumn.setPrefWidth(110);
        symptomsColumn.setPrefWidth(150);
        diagnosisColumn.setPrefWidth(150);
        treatmentColumn.setPrefWidth(180);
        notesColumn.setPrefWidth(200);

        table.setPlaceholder(
                new Label("Select a patient to view history."));

        Label count = new Label("Total records: 0");

        patientBox.setOnAction(event -> {

            String selected = patientBox.getValue();

            if (selected == null) {
                return;
            }

            int patientId = patients.get(selected);

            List<MedicalRecord> history = records.stream()
                    .filter(record ->
                            record.getPatientId() == patientId)
                    .toList();

            table.setItems(
                    FXCollections.observableArrayList(history));

            count.setText("Total records: " + history.size());
        });

        Button back = new Button("Back to Dashboard");

        back.setOnAction(event ->
                navigator.showDashboard());

        Button refresh = new Button("Refresh");

        refresh.setOnAction(event -> navigator.showProtected(
                Permission.READ_MEDICAL_RECORDS,
                currentUser -> new PatientHistoryView(
                        navigator, currentUser).create()
        ));

        HBox buttons = new HBox(
                10, back, refresh, patientBox);

        VBox page = new VBox(
                15, title, doctorName, buttons, count, table);

        page.setPadding(new Insets(25));
        page.getStyleClass().add("page");

        VBox.setVgrow(table, Priority.ALWAYS);

        return page;
    }
}