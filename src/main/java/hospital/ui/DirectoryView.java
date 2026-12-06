package hospital.ui;

import hospital.DBConnection;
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

    static Parent doctors() throws SQLException {
        return directory("Doctors", """
                SELECT d.DoctorID, CONCAT(d.FirstName, ' ', d.LastName), d.Specialization,
                       p.DepartmentName, d.Phone, d.Email
                FROM Doctor d JOIN Department p ON p.DepartmentID = d.DepartmentID
                ORDER BY d.LastName, d.FirstName, d.DoctorID
                """, "ID", "Name", "Specialization", "Department", "Phone", "Email");
    }

    static Parent departments() throws SQLException {
        return directory("Departments", """
                SELECT DepartmentID, DepartmentName, Location, Phone
                FROM Department ORDER BY DepartmentName, DepartmentID
                """, "ID", "Name", "Location", "Phone");
    }

    private static Parent directory(String title, String sql, String... headers) throws SQLException {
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
        page.getStyleClass().add("page");
        VBox.setVgrow(table, Priority.ALWAYS);
        return page;
    }
}
