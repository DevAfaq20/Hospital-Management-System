package hospital;

/**
 * INHERITANCE: Patient extends Person.
 * COMPOSITION: a Patient "has a" Doctor (the assigned doctor).
 */
public class Patient extends Person implements Billable {

    /** Constant daily room charge. */
    public static final double ROOM_RATE_PER_DAY = 3000.0;

    private String disease;
    private Doctor assignedDoctor;
    private boolean admitted;
    private int daysAdmitted;

    public Patient(int id, String name, int age, String gender, String phone, String disease) {
        super(id, name, age, gender, phone);
        this.disease = disease;
    }

    public String getDisease() { return disease; }
    public void setDisease(String disease) { this.disease = disease; }
    public Doctor getAssignedDoctor() { return assignedDoctor; }
    public void setAssignedDoctor(Doctor assignedDoctor) { this.assignedDoctor = assignedDoctor; }
    public boolean isAdmitted() { return admitted; }
    public int getDaysAdmitted() { return daysAdmitted; }

    public void admit(int days) {
        this.admitted = true;
        this.daysAdmitted = days;
    }

    public void discharge() {
        this.admitted = false;
        this.daysAdmitted = 0;
    }

    public double getRoomCharges() {
        return admitted ? daysAdmitted * ROOM_RATE_PER_DAY : 0;
    }

    public double getDoctorCharges() {
        return assignedDoctor != null ? assignedDoctor.calculateCharge() : 0;
    }

    @Override
    public String getRole() {
        return "Patient";
    }

    /** Total = doctor consultation fee + room charges. */
    @Override
    public double calculateCharge() {
        return getDoctorCharges() + getRoomCharges();
    }
}
