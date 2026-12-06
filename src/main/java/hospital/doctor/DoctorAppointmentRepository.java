package hospital.doctor;

import hospital.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DoctorAppointmentRepository {

    public List<DoctorAppointment> findByDoctorId(int doctorId)
            throws SQLException {

        List<DoctorAppointment> appointments = new ArrayList<>();

        String sql = """
                SELECT a.AppointmentID,
                       a.PatientID,
                       CONCAT(p.FirstName, ' ', p.LastName) AS PatientName,
                       a.AppointmentDate,
                       a.Reason,
                       a.Status
                FROM Appointment a
                JOIN Patient p ON a.PatientID = p.PatientID
                WHERE a.DoctorID = ?
                ORDER BY a.AppointmentDate
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, doctorId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    DoctorAppointment appointment = new DoctorAppointment(
                            result.getInt("AppointmentID"),
                            result.getInt("PatientID"),
                            result.getString("PatientName"),
                            result.getTimestamp("AppointmentDate")
                                    .toLocalDateTime(),
                            result.getString("Reason"),
                            result.getString("Status")
                    );

                    appointments.add(appointment);
                }
            }
        }

        return appointments;
    }
}