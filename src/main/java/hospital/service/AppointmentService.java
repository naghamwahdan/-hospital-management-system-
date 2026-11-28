
package hospital.service;

import hospital.auth.Permission;
import hospital.auth.Role;
import hospital.auth.Session;
import hospital.auth.UserAccount;
import hospital.dao.AppointmentDAO;
import hospital.model.Appointment;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class AppointmentService {

    private final Session session;
    private final AppointmentDAO appointmentDAO;

    private static final Set<String> STATUSES =
            Set.of("Scheduled", "Completed", "Cancelled");

    public AppointmentService(Session session) {
        this.session = session;
        this.appointmentDAO = new AppointmentDAO();
    }

    // 1. Display appointments according to user permissions
    public List<Appointment> getAllAppointments()
            throws SQLException {

        UserAccount user =
                session.require(Permission.READ_APPOINTMENTS);

        if (user.role() == Role.DOCTOR) {
            return appointmentDAO.getAppointmentsByDoctor(
                    user.doctorId()
            );
        }

        return appointmentDAO.getAllAppointments();
    }

    // 2. Search appointments
    public List<Appointment> searchAppointments(String keyword)
            throws SQLException {

        UserAccount user =
                session.require(Permission.READ_APPOINTMENTS);

        if (keyword == null || keyword.isBlank()) {
            return getAllAppointments();
        }

        String search = keyword.trim();

        if (user.role() == Role.DOCTOR) {
            return appointmentDAO.searchAppointments(
                    search,
                    user.doctorId()
            );
        }

        return appointmentDAO.searchAppointments(search);
    }
    // 3. Find an appointment by ID
    public Appointment getAppointmentById(int id)
            throws SQLException {

        UserAccount user =
                session.require(Permission.READ_APPOINTMENTS);

        validateId(id);

        Appointment appointment =
                appointmentDAO.getAppointmentById(id);

        if (appointment != null &&
                user.role() == Role.DOCTOR) {

            session.requireOwnDoctor(
                    Permission.READ_APPOINTMENTS,
                    appointment.getDoctorId()
            );
        }

        return appointment;
    }

    // 4. Add a new appointment
    public int addAppointment(Appointment appointment)
            throws SQLException {

        session.require(Permission.WRITE_APPOINTMENTS);

        validateAppointment(appointment);

        if (!appointment.getAppointmentDate()
                .isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "New appointments must be in the future."
            );
        }

        // Prevent double booking
        if (!"Cancelled".equals(appointment.getStatus()) &&
                appointmentDAO.hasAppointmentConflict(
                        appointment.getDoctorId(),
                        appointment.getAppointmentDate(),
                        0
                )) {

            throw new IllegalArgumentException(
                    "Doctor already has an appointment at this time."
            );
        }

        return appointmentDAO.addAppointment(appointment);
    }

    // 5. Update an existing appointment
    public boolean updateAppointment(Appointment appointment)
            throws SQLException {

        session.require(Permission.WRITE_APPOINTMENTS);

        validateAppointment(appointment);
        validateId(appointment.getAppointmentId());

        // Exclude the appointment being edited
        if (!"Cancelled".equals(appointment.getStatus()) &&
                appointmentDAO.hasAppointmentConflict(
                        appointment.getDoctorId(),
                        appointment.getAppointmentDate(),
                        appointment.getAppointmentId()
                )) {

            throw new IllegalArgumentException(
                    "Doctor already has an appointment at this time."
            );
        }

        return appointmentDAO.updateAppointment(appointment);
    }

    // 6. Change appointment status
    public boolean updateStatus(int id, String status)
            throws SQLException {

        session.require(Permission.WRITE_APPOINTMENTS);

        validateId(id);
        validateStatus(status);

        // Check conflicts when activating an appointment
        if (!"Cancelled".equals(status)) {

            Appointment existing =
                    appointmentDAO.getAppointmentById(id);

            if (existing != null &&
                    appointmentDAO.hasAppointmentConflict(
                            existing.getDoctorId(),
                            existing.getAppointmentDate(),
                            id
                    )) {

                throw new IllegalArgumentException(
                        "Doctor already has an appointment at this time."
                );
            }
        }

        return appointmentDAO.updateStatus(id, status);
    }

    // 7. Delete appointment (Administrator only)
    public boolean deleteAppointment(int id)
            throws SQLException {

        session.require(Permission.DELETE_APPOINTMENTS);

        validateId(id);

        return appointmentDAO.deleteAppointment(id);
    }

    // 8. Validate appointment ID
    private void validateId(int id) {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid appointment ID."
            );
        }
    }

    // 9. Validate appointment status
    private void validateStatus(String status) {

        if (status == null || !STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Invalid appointment status."
            );
        }
    }

    // 10. Validate appointment information
    private void validateAppointment(Appointment appointment) {

        if (appointment == null) {
            throw new IllegalArgumentException(
                    "Appointment cannot be null."
            );
        }

        if (appointment.getPatientId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a patient."
            );
        }

        if (appointment.getDoctorId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a doctor."
            );
        }

        if (appointment.getAppointmentDate() == null) {
            throw new IllegalArgumentException(
                    "Appointment date is required."
            );
        }
        String reason = appointment.getReason();

        if (reason != null && reason.length() > 255) {
            throw new IllegalArgumentException(
                    "Appointment reason is too long."
            );
        }
        validateStatus(appointment.getStatus());
    }
}
