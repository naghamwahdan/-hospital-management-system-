package hospital.dao;
import hospital.DBConnection;
import hospital.model.Patient;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PatientDAO {
    // Convert a database row into a Patient object.
    private Patient mapPatient(ResultSet rs) throws SQLException {
        return new Patient(
                rs.getInt("PatientID"),
                rs.getString("FirstName"),
                rs.getString("LastName"),
                rs.getDate("DateOfBirth").toLocalDate(),
                rs.getString("Gender"),
                rs.getString("Phone"),
                rs.getString("Email"),
                rs.getString("Address"),
                rs.getString("BloodType")
        );
    }
    // Read all patients.
    public List<Patient> getAllPatients() throws SQLException {
        String sql = "SELECT * FROM Patient ORDER BY PatientID";
        List<Patient> patients = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                patients.add(mapPatient(rs));
            }
        }
        return patients;
    }
    // Search patients by name, phone, ID, gender, or blood type.
    public List<Patient> searchPatients(String keyword)
            throws SQLException {
        String term = keyword.trim();
        String exactMatch = switch (term.toUpperCase(Locale.ROOT)) {
            case "MALE", "FEMALE", "OTHER" -> "UPPER(Gender) = ?";
            case "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-" -> "UPPER(BloodType) = ?";
            default -> null;
        };
        String condition = exactMatch != null ? exactMatch : """
                FirstName LIKE ?
                OR LastName LIKE ?
                OR Phone LIKE ?
                OR CAST(PatientID AS CHAR) LIKE ?
                """;
        String sql = "SELECT * FROM Patient WHERE " + condition + " ORDER BY PatientID";
        List<Patient> patients = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (exactMatch != null) {
                ps.setString(1, term.toUpperCase(Locale.ROOT));
            } else {
                String search = "%" + term + "%";
                for (int i = 1; i <= 4; i++) {
                    ps.setString(i, search);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    patients.add(mapPatient(rs));
                }
            }
        }
        return patients;
    }
    // Find one patient by ID.
    public Patient getPatientById(int id) throws SQLException {
        String sql = "SELECT * FROM Patient WHERE PatientID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapPatient(rs);
                }
            }
        }
        return null;
    }
    // Add a new patient and return the generated ID.
    public int addPatient(Patient patient) throws SQLException {
        String sql = """
                INSERT INTO Patient
                (FirstName, LastName, DateOfBirth, Gender,
                 Phone, Email, Address, BloodType)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            setPatientFields(ps, patient);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    patient.setPatientId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Patient ID was not generated.");
    }
    // Update an existing patient.
    public boolean updatePatient(Patient patient)
            throws SQLException {
        String sql = """
                UPDATE Patient
                SET FirstName = ?, LastName = ?,
                    DateOfBirth = ?, Gender = ?,
                    Phone = ?, Email = ?,
                    Address = ?, BloodType = ?
                WHERE PatientID = ?
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            setPatientFields(ps, patient);
            ps.setInt(9, patient.getPatientId());

            return ps.executeUpdate() > 0;
        }
    }
    // Delete a patient by ID.
    public boolean deletePatient(int id) throws SQLException {
        String sql = "DELETE FROM Patient WHERE PatientID = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
    // Shared parameters for INSERT and UPDATE.
    private void setPatientFields(
            PreparedStatement ps, Patient patient)
            throws SQLException {
        ps.setString(1, patient.getFirstName());
        ps.setString(2, patient.getLastName());
        ps.setDate(3, Date.valueOf(patient.getDateOfBirth()));
        ps.setString(4, patient.getGender());
        ps.setString(5, patient.getPhone());
        ps.setString(6, patient.getEmail());
        ps.setString(7, patient.getAddress());
        ps.setString(8, patient.getBloodType());
    }
}
