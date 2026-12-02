package hospital.ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
public class ReceptionistDashboard extends VBox {

    public ReceptionistDashboard(
            String fullName,
            Runnable openPatients,
            Runnable openAppointments,
            Runnable logout) {

        setSpacing(20);
        setPadding(new Insets(30));
        setAlignment(Pos.TOP_LEFT);
        getStyleClass().add("page");

        Label title = new Label("Receptionist Dashboard");
        title.setStyle(
                "-fx-font-size: 26px; -fx-font-weight: bold;"
        );
        Label welcome = new Label("Welcome, " + fullName);
        Label description = new Label(
                "Manage patients and appointments from one place."
        );
        Button patientsButton = new Button("Manage Patients");
        Button appointmentsButton = new Button("Manage Appointments");
        Button logoutButton = new Button("Log out");
        patientsButton.setPrefSize(210, 70);
        appointmentsButton.setPrefSize(210, 70);
        patientsButton.setOnAction(e -> openPatients.run());
        appointmentsButton.setOnAction(e -> openAppointments.run());
        logoutButton.setOnAction(e -> logout.run());
        HBox actions = new HBox(
                15,
                patientsButton,
                appointmentsButton
        );
        getChildren().addAll(
                title,
                welcome,
                description,
                actions,
                logoutButton
        );
    }
}
