package hospital.medical;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.time.LocalDate;

public class MedicalRecordForm {

    public record FormData(
            LocalDate recordDate,
            String symptoms,
            String diagnosis,
            String treatment,
            String notes
    ) {}

    public static FormData show(MedicalRecord existing) {

        Dialog<FormData> dialog = new Dialog<>();
        hospital.ui.Navigator.styleDialog(dialog);

        dialog.setTitle(existing == null
                ? "Add Medical Record"
                : "Edit Medical Record");

        ButtonType saveButton = new ButtonType(
                "Save", ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton, ButtonType.CANCEL);

        DatePicker date = new DatePicker(LocalDate.now());

        TextArea symptoms = new TextArea();
        TextArea diagnosis = new TextArea();
        TextArea treatment = new TextArea();
        TextArea notes = new TextArea();

        symptoms.setPrefRowCount(3);
        diagnosis.setPrefRowCount(3);
        treatment.setPrefRowCount(3);
        notes.setPrefRowCount(3);

        symptoms.setWrapText(true);
        diagnosis.setWrapText(true);
        treatment.setWrapText(true);
        notes.setWrapText(true);

        if (existing != null) {
            date.setValue(existing.getRecordDate());
            symptoms.setText(existing.getSymptoms());
            diagnosis.setText(existing.getDiagnosis());
            treatment.setText(existing.getTreatment());
            notes.setText(existing.getNotes());
        }

        GridPane grid = new GridPane();

        grid.setHgap(15);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));
        grid.setPrefWidth(550);

        grid.add(new Label("Record Date:"), 0, 0);
        grid.add(date, 1, 0);

        grid.add(new Label("Symptoms:"), 0, 1);
        grid.add(symptoms, 1, 1);

        grid.add(new Label("Diagnosis:"), 0, 2);
        grid.add(diagnosis, 1, 2);

        grid.add(new Label("Treatment:"), 0, 3);
        grid.add(treatment, 1, 3);

        grid.add(new Label("Notes:"), 0, 4);
        grid.add(notes, 1, 4);

        GridPane.setHgrow(symptoms, Priority.ALWAYS);
        GridPane.setHgrow(diagnosis, Priority.ALWAYS);
        GridPane.setHgrow(treatment, Priority.ALWAYS);
        GridPane.setHgrow(notes, Priority.ALWAYS);

        dialog.getDialogPane().setContent(grid);

        dialog.getDialogPane().lookupButton(saveButton)
                .disableProperty().bind(
                        date.valueProperty().isNull()
                                .or(diagnosis.textProperty().isEmpty())
                );

        dialog.setResultConverter(button -> {

            if (button == saveButton) {

                return new FormData(
                        date.getValue(),
                        symptoms.getText(),
                        diagnosis.getText(),
                        treatment.getText(),
                        notes.getText()
                );
            }

            return null;
        });

        return dialog.showAndWait().orElse(null);
    }
}