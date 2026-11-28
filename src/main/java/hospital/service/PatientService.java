
package hospital.service;

import hospital.auth.Permission;
import hospital.auth.Session;
import hospital.dao.PatientDAO;
import hospital.model.Patient;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public class PatientService {

    private final Session session;
    private final PatientDAO patientDAO;

    private static final Set<String> GENDERS =
            Set.of("Male", "Female");

    private static final Set<String> BLOOD_TYPES =
            Set.of("A+", "A-", "B+", "B-",
                    "AB+", "AB-", "O+", "O-");

    public PatientService(Session session) {
        this.session = session;
        this.patientDAO = new PatientDAO();
    }

    // Read all patients
    public List<Patient> getAllPatients()
            throws SQLException {

        session.require(Permission.READ_PATIENTS);
        return patientDAO.getAllPatients();
    }

    // Search patients by name, phone, or ID
    public List<Patient> searchPatients(String keyword)
            throws SQLException {

        session.require(Permission.READ_PATIENTS);

        if (keyword == null || keyword.isBlank()) {
            return patientDAO.getAllPatients();
        }

        return patientDAO.searchPatients(keyword);
    }

    // Find a patient by ID
    public Patient getPatientById(int id)
            throws SQLException {

        session.require(Permission.READ_PATIENTS);

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid patient ID.");
        }
        return patientDAO.getPatientById(id);
    }

    // Add a new patient
    public int addPatient(Patient patient)
            throws SQLException {

        session.require(Permission.WRITE_PATIENTS);
        validatePatient(patient);

        return patientDAO.addPatient(patient);
    }

    // Update patient information
    public boolean updatePatient(Patient patient)
            throws SQLException {

        session.require(Permission.WRITE_PATIENTS);
        validatePatient(patient);

        if (patient.getPatientId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid patient ID.");
        }

        return patientDAO.updatePatient(patient);
    }

    // Delete a patient (Administrator only)
    public boolean deletePatient(int id)
            throws SQLException {

        session.require(Permission.DELETE_PATIENTS);

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid patient ID.");
        }

        return patientDAO.deletePatient(id);
    }

    // Validate patient data before saving
    private void validatePatient(Patient patient) {

        if (patient == null) {
            throw new IllegalArgumentException(
                    "Patient cannot be null.");
        }

        // Validate first name
        if (patient.getFirstName() == null ||
                patient.getFirstName().isBlank()) {

            throw new IllegalArgumentException(
                    "First name is required.");
        }

        // Validate last name
        if (patient.getLastName() == null ||
                patient.getLastName().isBlank()) {

            throw new IllegalArgumentException(
                    "Last name is required.");
        }

        // Validate name length
        if (patient.getFirstName().length() > 50 ||
                patient.getLastName().length() > 50) {

            throw new IllegalArgumentException(
                    "Patient name is too long.");
        }

        // Validate date of birth
        LocalDate birthDate = patient.getDateOfBirth();

        if (birthDate == null ||
                birthDate.isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Enter a valid date of birth.");
        }

        // Validate gender
        if (!GENDERS.contains(patient.getGender())) {

            throw new IllegalArgumentException(
                    "Invalid gender.");
        }

        // Validate blood type
        if (patient.getBloodType() != null &&
                !patient.getBloodType().isBlank() &&
                !BLOOD_TYPES.contains(patient.getBloodType())) {

            throw new IllegalArgumentException(
                    "Invalid blood type.");
        }

        // Check phone length
        if (patient.getPhone() != null &&
                patient.getPhone().length() > 25) {

            throw new IllegalArgumentException(
                    "Phone number is too long.");
        }

        // Validate phone format (with or without dashes)
        String phone = patient.getPhone();

        if (phone != null && !phone.isBlank() &&
                !phone.trim().replace("-", "")
                        .matches("^(059|056)[0-9]{7}$")) {

            throw new IllegalArgumentException(
                    "Phone must contain 10 digits and start with 059 or 056.");
        }

        // Check email length
        if (patient.getEmail() != null &&
                patient.getEmail().length() > 120) {

            throw new IllegalArgumentException(
                    "Email is too long.");
        }

        // Email is required
        String email = patient.getEmail();

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email is required.");
        }

        // Validate email format
        if (!email.trim().matches(
                "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        )) {
            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        // Validate address length
        if (patient.getAddress() != null &&
                patient.getAddress().length() > 255) {
            throw new IllegalArgumentException(
                    "Address is too long.");
        }
    }
}
