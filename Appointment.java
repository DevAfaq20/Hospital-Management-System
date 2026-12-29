package hospital;

import java.time.LocalDate;

/** An appointment links one Patient with one Doctor on a given date. */
public class Appointment {

    public enum Status { SCHEDULED, COMPLETED, CANCELLED }

    private final int id;
    private final Patient patient;
    private final Doctor doctor;
    private final LocalDate date;
    private final String reason;
    private Status status = Status.SCHEDULED;

    public Appointment(int id, Patient patient, Doctor doctor, LocalDate date, String reason) {
        this.id = id;
        this.patient = patient;
        this.doctor = doctor;
        this.date = date;
        this.reason = reason;
    }

    public int getId() { return id; }
    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public LocalDate getDate() { return date; }
    public String getReason() { return reason; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
