package hospital.medical;

import java.time.LocalDate;

public class MedicalRecord {

    private final int recordId;
    private final int patientId;
    private final int doctorId;
    private final int appointmentId;
    private final String patientName;
    private final LocalDate recordDate;
    private final String symptoms;
    private final String diagnosis;
    private final String treatment;
    private final String notes;

    public MedicalRecord(int recordId,
                         int patientId,
                         int doctorId,
                         int appointmentId,
                         String patientName,
                         LocalDate recordDate,
                         String symptoms,
                         String diagnosis,
                         String treatment,
                         String notes) {

        this.recordId = recordId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.appointmentId = appointmentId;
        this.patientName = patientName;
        this.recordDate = recordDate;
        this.symptoms = symptoms;
        this.diagnosis = diagnosis;
        this.treatment = treatment;
        this.notes = notes;
    }

    public int getRecordId() {
        return recordId;
    }

    public int getPatientId() {
        return patientId;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public int getAppointmentId() {
        return appointmentId;
    }

    public String getPatientName() {
        return patientName;
    }

    public LocalDate getRecordDate() {
        return recordDate;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getTreatment() {
        return treatment;
    }

    public String getNotes() {
        return notes;
    }
}