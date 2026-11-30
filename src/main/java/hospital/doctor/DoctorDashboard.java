package hospital.doctor;
import hospital.medical.PatientHistoryView;

import hospital.medical.MedicalRecordsView;
import hospital.auth.UserAccount;
import hospital.ui.Navigator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class DoctorDashboard {

    private final Navigator navigator;
    private final UserAccount user;

    public DoctorDashboard(Navigator navigator, UserAccount user) {
        this.navigator = navigator;
        this.user = user;
    }

    public Parent create() {

        Label title = new Label("Doctor Dashboard");
        title.getStyleClass().add("heading");

        Label welcome = new Label("Welcome, " + user.fullName());

        Button appointments = new Button("My Appointments");
        appointments.setOnAction(event -> navigator.showProtected(
                hospital.auth.Permission.READ_APPOINTMENTS,
                currentUser -> new MyAppointmentsView(
                        navigator, currentUser).create()
        ));
        Button records = new Button("Medical Records");
        records.setOnAction(event -> navigator.showProtected(
                hospital.auth.Permission.READ_MEDICAL_RECORDS,
                currentUser -> new MedicalRecordsView(
                        navigator, currentUser).create()
        ));
        Button history = new Button("Patient History");
        history.setOnAction(event -> navigator.showProtected(
                hospital.auth.Permission.READ_MEDICAL_RECORDS,
                currentUser -> new PatientHistoryView(
                        navigator, currentUser).create()
        ));

        Button logout = new Button("Log out");

        appointments.setPrefWidth(250);
        records.setPrefWidth(250);
        history.setPrefWidth(250);
        logout.setPrefWidth(250);

        logout.setOnAction(event -> navigator.showLogin());

        VBox page = new VBox(20);

        page.setPadding(new Insets(30));
        page.setAlignment(Pos.CENTER);
        page.getStyleClass().add("page");

        page.getChildren().addAll(
                title,
                welcome,
                appointments,
                records,
                history,
                logout
        );

        return page;
    }
}
