package hospital.doctor;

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
import java.time.LocalDateTime;

public class MyAppointmentsView {

    private final Navigator navigator;
    private final UserAccount user;

    private final DoctorAppointmentRepository repository =
            new DoctorAppointmentRepository();

    private final TableView<DoctorAppointment> table =
            new TableView<>();

    public MyAppointmentsView(Navigator navigator, UserAccount user) {
        this.navigator = navigator;
        this.user = user;
    }

    public Parent create() throws SQLException {

        Label title = new Label("My Appointments");
        title.getStyleClass().add("heading");

        Label doctorName = new Label("Doctor: " + user.fullName());

        TableColumn<DoctorAppointment, Integer> idColumn =
                new TableColumn<>("Appointment ID");

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("appointmentId"));

        TableColumn<DoctorAppointment, Integer> patientIdColumn =
                new TableColumn<>("Patient ID");

        patientIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("patientId"));

        TableColumn<DoctorAppointment, String> nameColumn =
                new TableColumn<>("Patient Name");

        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("patientName"));

        TableColumn<DoctorAppointment, LocalDateTime> dateColumn =
                new TableColumn<>("Date and Time");

        dateColumn.setCellValueFactory(
                new PropertyValueFactory<>("appointmentDate"));
        dateColumn.setCellFactory(column -> new TableCell<DoctorAppointment, LocalDateTime>() {

            private final java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter.ofPattern(
                            "dd/MM/yyyy HH:mm");

            @Override
            protected void updateItem(LocalDateTime date, boolean empty) {
                super.updateItem(date, empty);

                setText(empty || date == null
                        ? null
                        : date.format(formatter));
            }
        });

        TableColumn<DoctorAppointment, String> reasonColumn =
                new TableColumn<>("Reason");

        reasonColumn.setCellValueFactory(
                new PropertyValueFactory<>("reason"));

        TableColumn<DoctorAppointment, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("status"));

        table.getColumns().addAll(
                idColumn,
                patientIdColumn,
                nameColumn,
                dateColumn,
                reasonColumn,
                statusColumn
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);

        table.setPlaceholder(
                new Label("No appointments found."));

        Button back = new Button("Back to Dashboard");
        back.setOnAction(event -> navigator.showDashboard());

        Button refresh = new Button("Refresh");
        refresh.setOnAction(event -> navigator.showProtected(
                hospital.auth.Permission.READ_APPOINTMENTS,
                currentUser -> new MyAppointmentsView(
                        navigator, currentUser).create()
        ));

        HBox buttons = new HBox(10, back, refresh);

        loadAppointments();

        VBox page = new VBox(15, title, doctorName, buttons, table);

        page.setPadding(new Insets(25));
        page.getStyleClass().add("page");

        VBox.setVgrow(table, Priority.ALWAYS);

        return page;
    }

    private void loadAppointments() throws SQLException {

        if (user.doctorId() == null) {
            throw new SecurityException(
                    "No doctor is linked to this account.");
        }

        table.setItems(FXCollections.observableArrayList(
                repository.findByDoctorId(user.doctorId())
        ));
    }
}