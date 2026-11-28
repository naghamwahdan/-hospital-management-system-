
package hospital.dao;

import hospital.DBConnection;
import hospital.model.Appointment;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentDAO {

    private static final String APPOINTMENT_DETAILS = """
            SELECT a.*,
                   CONCAT(p.FirstName, ' ', p.LastName) AS PatientName,
                   CONCAT(d.FirstName, ' ', d.LastName) AS DoctorName
            FROM Appointment a
            JOIN Patient p ON p.PatientID = a.PatientID
            JOIN Doctor d ON d.DoctorID = a.DoctorID
            """;

    // Convert a database row to an Appointment object
    private Appointment mapAppointment(ResultSet rs)
            throws SQLException {

        Appointment appointment = new Appointment(
                rs.getInt("AppointmentID"),
                rs.getInt("PatientID"),
                rs.getInt("DoctorID"),
                rs.getTimestamp("AppointmentDate").toLocalDateTime(),
                rs.getString("Reason"),
                rs.getString("Status")
        );

        appointment.setPatientName(rs.getString("PatientName"));
        appointment.setDoctorName(rs.getString("DoctorName"));

        return appointment;
    }

    // Read all appointments
    public List<Appointment> getAllAppointments()
            throws SQLException {

        String sql = APPOINTMENT_DETAILS
                + " ORDER BY a.AppointmentDate";

        return queryAppointments(sql, null, null);
    }

    // Read appointments assigned to one doctor
    public List<Appointment> getAppointmentsByDoctor(int doctorId)
            throws SQLException {

        String sql = APPOINTMENT_DETAILS
                + " WHERE a.DoctorID = ? ORDER BY a.AppointmentDate";

        return queryAppointments(sql, null, doctorId);
    }

    // Search appointments without a doctor restriction
    public List<Appointment> searchAppointments(String keyword)
            throws SQLException {

        return searchAppointments(keyword, null);
    }

    // Search appointments, optionally limited to one doctor
    public List<Appointment> searchAppointments(
            String keyword, Integer doctorId)
            throws SQLException {

        if (keyword == null || keyword.isBlank()) {
            return doctorId == null
                    ? getAllAppointments()
                    : getAppointmentsByDoctor(doctorId);
        }

        String sql = APPOINTMENT_DETAILS + """
                WHERE (
                       CONCAT(p.FirstName, ' ', p.LastName) LIKE ?
                    OR CONCAT(d.FirstName, ' ', d.LastName) LIKE ?
                    OR CAST(a.AppointmentID AS CHAR) LIKE ?
                    OR CAST(a.PatientID AS CHAR) LIKE ?
                    OR CAST(a.DoctorID AS CHAR) LIKE ?
                    OR DATE_FORMAT(a.AppointmentDate, '%Y-%m-%d') LIKE ?
                    OR CAST(a.AppointmentDate AS CHAR) LIKE ?
                    OR a.Status LIKE ?
                )
                """;

        if (doctorId != null) {
            sql += " AND a.DoctorID = ?";
        }

        sql += " ORDER BY a.AppointmentDate";

        return queryAppointments(sql, keyword.trim(), doctorId);
    }

    // Shared method for reading appointments from database
    private List<Appointment> queryAppointments(
            String sql, String keyword, Integer doctorId)
            throws SQLException {

        List<Appointment> appointments = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            int index = 1;

            if (keyword != null) {
                String pattern = "%" + keyword + "%";

                for (int i = 0; i < 8; i++) {
                    ps.setString(index++, pattern);
                }
            }
            if (doctorId != null) {
                ps.setInt(index, doctorId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    appointments.add(mapAppointment(rs));
                }
            }
        }
        return appointments;
    }

    // Find an appointment by ID
    public Appointment getAppointmentById(int id)
            throws SQLException {

        String sql = APPOINTMENT_DETAILS
                + " WHERE a.AppointmentID = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAppointment(rs);
                }
            }
        }

        return null;
    }

    // Add a new appointment
    public int addAppointment(Appointment appointment)
            throws SQLException {

        String sql = """
                INSERT INTO Appointment
                (PatientID, DoctorID, AppointmentDate,
                 Reason, Status)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            setAppointmentFields(ps, appointment);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    appointment.setAppointmentId(id);
                    return id;
                }
            }
        }

        throw new SQLException("Appointment ID was not generated.");
    }

    // Update an existing appointment
    public boolean updateAppointment(Appointment appointment)
            throws SQLException {

        String sql = """
                UPDATE Appointment
                SET PatientID = ?,
                    DoctorID = ?,
                    AppointmentDate = ?,
                    Reason = ?,
                    Status = ?
                WHERE AppointmentID = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            setAppointmentFields(ps, appointment);
            ps.setInt(6, appointment.getAppointmentId());

            return ps.executeUpdate() > 0;
        }
    }

    // Change appointment status
    public boolean updateStatus(int id, String status)
            throws SQLException {

        String sql = """
                UPDATE Appointment
                SET Status = ?
                WHERE AppointmentID = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, id);

            return ps.executeUpdate() > 0;
        }
    }

    // Delete an appointment
    public boolean deleteAppointment(int id)
            throws SQLException {

        String sql = """
                DELETE FROM Appointment
                WHERE AppointmentID = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // Shared fields for INSERT and UPDATE
    private void setAppointmentFields(
            PreparedStatement ps, Appointment appointment)
            throws SQLException {

        ps.setInt(1, appointment.getPatientId());
        ps.setInt(2, appointment.getDoctorId());

        ps.setTimestamp(
                3,
                Timestamp.valueOf(
                        appointment.getAppointmentDate()
                )
        );

        ps.setString(4, appointment.getReason());
        ps.setString(5, appointment.getStatus());
    }

    // Check appointment conflict
    public boolean hasAppointmentConflict(
            int doctorId,
            LocalDateTime appointmentDate,
            int excludeAppointmentId)
            throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM Appointment
                WHERE DoctorID = ?
                  AND AppointmentDate = ?
                  AND AppointmentID <> ?
                  AND Status <> 'Cancelled'
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, doctorId);

            ps.setTimestamp(
                    2,
                    Timestamp.valueOf(appointmentDate)
            );

            ps.setInt(3, excludeAppointmentId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
