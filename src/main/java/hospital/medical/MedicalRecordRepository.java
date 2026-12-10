package hospital.medical;

import hospital.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MedicalRecordRepository {

    // READ
    public List<MedicalRecord> findByDoctorId(int doctorId)
            throws SQLException {

        return findRecords(doctorId);
    }

    List<MedicalRecord> findAll() throws SQLException {
        return findRecords(null);
    }

    private List<MedicalRecord> findRecords(Integer doctorId) throws SQLException {
        List<MedicalRecord> records = new ArrayList<>();

        String sql = """
                SELECT m.*,
                CONCAT(p.FirstName, ' ', p.LastName) AS PatientName
                FROM MedicalRecord m
                JOIN Patient p ON m.PatientID = p.PatientID
                """ + (doctorId == null ? "" : "WHERE m.DoctorID = ? ")
                + "ORDER BY m.RecordDate DESC, m.RecordID DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            if (doctorId != null) {
                statement.setInt(1, doctorId);
            }

            try (ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    records.add(new MedicalRecord(
                            rs.getInt("RecordID"),
                            rs.getInt("PatientID"),
                            rs.getInt("DoctorID"),
                            rs.getInt("AppointmentID"),
                            rs.getString("PatientName"),
                            rs.getDate("RecordDate").toLocalDate(),
                            rs.getString("Symptoms"),
                            rs.getString("Diagnosis"),
                            rs.getString("Treatment"),
                            rs.getString("Notes")
                    ));
                }
            }
        }

        return records;
    }

    // CREATE
    public boolean insert(int patientId,
                          int doctorId,
                          int appointmentId,
                          LocalDate recordDate,
                          String symptoms,
                          String diagnosis,
                          String treatment,
                          String notes) throws SQLException {

        String sql = """
                INSERT INTO MedicalRecord
                (PatientID, DoctorID, AppointmentID, RecordDate,
                 Symptoms, Diagnosis, Treatment, Notes)
                SELECT PatientID, DoctorID, AppointmentID,
                       ?, ?, ?, ?, ?
                FROM Appointment
                WHERE AppointmentID = ?
                AND PatientID = ?
                AND DoctorID = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, Date.valueOf(recordDate));
            statement.setString(2, symptoms);
            statement.setString(3, diagnosis);
            statement.setString(4, treatment);
            statement.setString(5, notes);
            statement.setInt(6, appointmentId);
            statement.setInt(7, patientId);
            statement.setInt(8, doctorId);

            return statement.executeUpdate() > 0;
        }
    }

    // UPDATE
    public boolean update(int recordId,
                          int doctorId,
                          LocalDate recordDate,
                          String symptoms,
                          String diagnosis,
                          String treatment,
                          String notes) throws SQLException {

        String sql = """
                UPDATE MedicalRecord
                SET RecordDate = ?,
                    Symptoms = ?,
                    Diagnosis = ?,
                    Treatment = ?,
                    Notes = ?
                WHERE RecordID = ?
                AND DoctorID = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, Date.valueOf(recordDate));
            statement.setString(2, symptoms);
            statement.setString(3, diagnosis);
            statement.setString(4, treatment);
            statement.setString(5, notes);
            statement.setInt(6, recordId);
            statement.setInt(7, doctorId);

            return statement.executeUpdate() > 0;
        }
    }

    // DELETE
    public boolean delete(int recordId, int doctorId)
            throws SQLException {

        String sql = """
                DELETE FROM MedicalRecord
                WHERE RecordID = ?
                AND DoctorID = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, recordId);
            statement.setInt(2, doctorId);

            return statement.executeUpdate() > 0;
        }
    }

    // CHECK DUPLICATE RECORDS
    public boolean appointmentHasRecord(int appointmentId,
                                        int doctorId)
            throws SQLException {

        String sql = """
                SELECT RecordID
                FROM MedicalRecord
                WHERE AppointmentID = ?
                AND DoctorID = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, appointmentId);
            statement.setInt(2, doctorId);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }
}