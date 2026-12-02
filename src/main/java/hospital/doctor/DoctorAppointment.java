package hospital.doctor;

import java.time.LocalDateTime;

public class DoctorAppointment {

    private final int appointmentId;
    private final int patientId;
    private final String patientName;
    private final LocalDateTime appointmentDate;
    private final String reason;
    private final String status;

    public DoctorAppointment(int appointmentId,
                             int patientId,
                             String patientName,
                             LocalDateTime appointmentDate,
                             String reason,
                             String status) {

        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.patientName = patientName;
        this.appointmentDate = appointmentDate;
        this.reason = reason;
        this.status = status;
    }

    public int getAppointmentId() {
        return appointmentId;
    }

    public int getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public LocalDateTime getAppointmentDate() {
        return appointmentDate;
    }

    public String getReason() {
        return reason;
    }

    public String getStatus() {
        return status;
    }
}