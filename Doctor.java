package hospital;

/**
 * INHERITANCE: Doctor extends Person and adds its own data.
 * POLYMORPHISM: overrides getRole() and calculateCharge().
 */
public class Doctor extends Person implements Billable {

    private String specialization;
    private double consultationFee;

    public Doctor(int id, String name, int age, String gender, String phone,
                  String specialization, double consultationFee) {
        super(id, name, age, gender, phone);
        this.specialization = specialization;
        this.consultationFee = consultationFee;
    }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public double getConsultationFee() { return consultationFee; }
    public void setConsultationFee(double consultationFee) { this.consultationFee = consultationFee; }

    @Override
    public String getRole() {
        return "Doctor";
    }

    @Override
    public double calculateCharge() {
        return consultationFee;
    }

    @Override
    public String toString() {
        return "Dr. " + getName() + " (" + specialization + ")";
    }
}
