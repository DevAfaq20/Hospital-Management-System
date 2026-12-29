package hospital;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Business-logic layer. It keeps records in ArrayLists and automatically
 * persists every change to local files in the "data" folder via DataStore.
 */
public class HospitalService {

    private final DataStore dataStore;
    private final ArrayList<Patient> patients = new ArrayList<>();
    private final ArrayList<Doctor> doctors = new ArrayList<>();
    private final ArrayList<Appointment> appointments = new ArrayList<>();
    private final ArrayList<String> billHistory = new ArrayList<>();

    private int personSeq = 1;
    private int appointmentSeq = 1;
    private int billSeq = 1;
    private boolean loading = false;
    private boolean autoSave = true;
    private boolean unsavedChanges = false;

    public HospitalService() {
        this(new DataStore());
    }

    public HospitalService(DataStore dataStore) {
        this.dataStore = dataStore;
        loading = true;
        try {
            if (dataStore.hasSavedData()) {
                try {
                    DataStore.Snapshot snap = dataStore.load();
                    doctors.addAll(snap.doctors);
                    patients.addAll(snap.patients);
                    appointments.addAll(snap.appointments);
                    billHistory.addAll(snap.billHistory);
                    personSeq = snap.personSeq;
                    appointmentSeq = snap.appointmentSeq;
                    billSeq = snap.billSeq;
                } catch (IOException e) {
                    System.err.println("Could not load saved data (" + e.getMessage() + "). Starting with sample data.");
                    loadSampleData();
                }
            } else {
                loadSampleData();
                saveSafely();
            }
        } finally {
            loading = false;
        }
    }

    private void persist() throws HospitalException {
        if (loading) return;
        if (!autoSave) {
            unsavedChanges = true;
            return;
        }
        saveNow();
    }

    /** Writes all current records to disk immediately (even in Temporary Mode). */
    public void saveNow() throws HospitalException {
        try {
            dataStore.save(doctors, patients, appointments, billHistory, personSeq, appointmentSeq, billSeq);
            unsavedChanges = false;
        } catch (IOException e) {
            throw new HospitalException("Could not save data to " + dataStore.getDataDir() + ": " + e.getMessage());
        }
    }

    /** Reloads all records from disk, discarding any unsaved temporary changes. */
    public void reloadFromDisk() throws HospitalException {
        if (!dataStore.hasSavedData()) {
            throw new HospitalException("No saved data files found in " + dataStore.getDataDir());
        }
        loading = true;
        try {
            DataStore.Snapshot snap = dataStore.load();
            doctors.clear();
            patients.clear();
            appointments.clear();
            billHistory.clear();
            doctors.addAll(snap.doctors);
            patients.addAll(snap.patients);
            appointments.addAll(snap.appointments);
            billHistory.addAll(snap.billHistory);
            personSeq = snap.personSeq;
            appointmentSeq = snap.appointmentSeq;
            billSeq = snap.billSeq;
            unsavedChanges = false;
        } catch (IOException e) {
            throw new HospitalException("Could not read data from " + dataStore.getDataDir() + ": " + e.getMessage());
        } finally {
            loading = false;
        }
    }

    public boolean isAutoSave() { return autoSave; }
    public void setAutoSave(boolean autoSave) { this.autoSave = autoSave; }
    public boolean hasUnsavedChanges() { return unsavedChanges; }
    public DataStore getDataStore() { return dataStore; }

    private void saveSafely() {
        try {
            dataStore.save(doctors, patients, appointments, billHistory, personSeq, appointmentSeq, billSeq);
        } catch (IOException e) {
            System.err.println("Warning: could not write initial data to "
                    + dataStore.getDataDir() + ": " + e.getMessage());
        }
    }

    // ---------------------------------------------------------- validation
    private void require(String value, String field) throws HospitalException {
        if (value == null || value.trim().isEmpty()) {
            throw new HospitalException(field + " must not be empty.");
        }
    }

    private int parseAge(String text) throws HospitalException {
        try {
            int age = Integer.parseInt(text.trim());
            if (age < 0 || age > 120) throw new HospitalException("Age must be between 0 and 120.");
            return age;
        } catch (NumberFormatException e) {
            throw new HospitalException("Age must be a number.");
        }
    }

    // ------------------------------------------------------------- patients
    public Patient addPatient(String name, String age, String gender, String phone, String disease)
            throws HospitalException {
        require(name, "Name");
        require(phone, "Phone");
        require(disease, "Disease");
        Patient p = new Patient(personSeq++, name.trim(), parseAge(age), gender, phone.trim(), disease.trim());
        patients.add(p);
        persist();
        return p;
    }

    public Patient findPatient(int id) throws HospitalException {
        for (Patient p : patients) {
            if (p.getId() == id) return p;
        }
        throw new HospitalException("Patient #" + id + " not found.");
    }

    public Patient updatePatient(int id, String name, String age, String gender, String phone, String disease)
            throws HospitalException {
        require(name, "Name");
        require(phone, "Phone");
        require(disease, "Disease");
        Patient p = findPatient(id);
        p.setName(name.trim());
        p.setAge(parseAge(age));
        p.setGender(gender);
        p.setPhone(phone.trim());
        p.setDisease(disease.trim());
        persist();
        return p;
    }

    public void deletePatient(int id) throws HospitalException {
        Patient p = findPatient(id);
        appointments.removeIf(a -> a.getPatient() == p);
        patients.remove(p);
        persist();
    }

    public List<Patient> searchPatients(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        ArrayList<Patient> result = new ArrayList<>();
        for (Patient p : patients) {
            if (q.isEmpty() || p.getName().toLowerCase().contains(q)
                    || p.getDisease().toLowerCase().contains(q)
                    || String.valueOf(p.getId()).equals(q)) {
                result.add(p);
            }
        }
        return result;
    }

    public void assignDoctor(int patientId, int doctorId) throws HospitalException {
        findPatient(patientId).setAssignedDoctor(findDoctor(doctorId));
        persist();
    }

    public void admitPatient(int patientId, String days) throws HospitalException {
        Patient p = findPatient(patientId);
        if (p.isAdmitted()) throw new HospitalException(p.getName() + " is already admitted.");
        try {
            int d = Integer.parseInt(days.trim());
            if (d <= 0) throw new HospitalException("Days must be greater than zero.");
            p.admit(d);
            persist();
        } catch (NumberFormatException e) {
            throw new HospitalException("Days must be a whole number.");
        }
    }

    /** Generates the final bill, records it, and discharges the patient. */
    public double dischargePatient(int patientId) throws HospitalException {
        Patient p = findPatient(patientId);
        double total = p.calculateCharge();
        billHistory.add("Bill #" + (billSeq++) + " | " + p.getName() + " | Doctor: Rs. "
                + String.format("%,.2f", p.getDoctorCharges()) + " | Room: Rs. "
                + String.format("%,.2f", p.getRoomCharges()) + " | TOTAL: Rs. "
                + String.format("%,.2f", total));
        p.discharge();
        persist();
        return total;
    }

    // -------------------------------------------------------------- doctors
    public Doctor addDoctor(String name, String age, String gender, String phone,
                            String specialization, String fee) throws HospitalException {
        require(name, "Name");
        require(phone, "Phone");
        require(specialization, "Specialization");
        double f;
        try {
            f = Double.parseDouble(fee.trim());
            if (f < 0) throw new HospitalException("Fee cannot be negative.");
        } catch (NumberFormatException e) {
            throw new HospitalException("Fee must be a number.");
        }
        Doctor d = new Doctor(personSeq++, name.trim(), parseAge(age), gender, phone.trim(),
                specialization.trim(), f);
        doctors.add(d);
        persist();
        return d;
    }

    public Doctor findDoctor(int id) throws HospitalException {
        for (Doctor d : doctors) {
            if (d.getId() == id) return d;
        }
        throw new HospitalException("Doctor #" + id + " not found.");
    }

    public Doctor updateDoctor(int id, String name, String age, String gender, String phone,
                               String specialization, String fee) throws HospitalException {
        require(name, "Name");
        require(phone, "Phone");
        require(specialization, "Specialization");
        double f;
        try {
            f = Double.parseDouble(fee.trim());
            if (f < 0) throw new HospitalException("Fee cannot be negative.");
        } catch (NumberFormatException e) {
            throw new HospitalException("Fee must be a number.");
        }
        Doctor d = findDoctor(id);
        d.setName(name.trim());
        d.setAge(parseAge(age));
        d.setGender(gender);
        d.setPhone(phone.trim());
        d.setSpecialization(specialization.trim());
        d.setConsultationFee(f);
        persist();
        return d;
    }

    public void deleteDoctor(int id) throws HospitalException {
        Doctor d = findDoctor(id);
        for (Patient p : patients) {
            if (p.getAssignedDoctor() == d) p.setAssignedDoctor(null);
        }
        appointments.removeIf(a -> a.getDoctor() == d);
        doctors.remove(d);
        persist();
    }

    // --------------------------------------------------------- appointments
    public Appointment bookAppointment(int patientId, int doctorId, String date, String reason)
            throws HospitalException {
        require(reason, "Reason");
        LocalDate when;
        try {
            when = LocalDate.parse(date.trim());
        } catch (DateTimeParseException e) {
            throw new HospitalException("Date must be in the format yyyy-MM-dd.");
        }
        if (when.isBefore(LocalDate.now())) throw new HospitalException("Date cannot be in the past.");
        Appointment a = new Appointment(appointmentSeq++, findPatient(patientId),
                findDoctor(doctorId), when, reason.trim());
        appointments.add(a);
        persist();
        return a;
    }

    public void updateAppointment(int id, Appointment.Status status) throws HospitalException {
        for (Appointment a : appointments) {
            if (a.getId() == id) {
                a.setStatus(status);
                persist();
                return;
            }
        }
        throw new HospitalException("Appointment #" + id + " not found.");
    }

    public void deleteAppointment(int id) throws HospitalException {
        boolean removed = appointments.removeIf(a -> a.getId() == id);
        if (!removed) throw new HospitalException("Appointment #" + id + " not found.");
        persist();
    }

    // -------------------------------------------------------------- getters
    public List<Patient> getPatients() { return patients; }
    public List<Doctor> getDoctors() { return doctors; }
    public List<Appointment> getAppointments() { return appointments; }
    public List<String> getBillHistory() { return billHistory; }

    /** POLYMORPHISM: one list holds Patients and Doctors as Person objects. */
    public List<Person> getAllPeople() {
        ArrayList<Person> all = new ArrayList<>();
        all.addAll(doctors);
        all.addAll(patients);
        return all;
    }

    // ---------------------------------------------------------- sample data
    private void loadSampleData() {
        try {
            addDoctor("Ayesha Khan", "42", "Female", "0300-1111111", "Cardiology", "2500");
            addDoctor("Bilal Ahmed", "38", "Male", "0301-2222222", "Neurology", "3000");
            addDoctor("Sara Malik", "35", "Female", "0302-3333333", "Pediatrics", "1800");
            addPatient("Usman Ali", "29", "Male", "0333-4444444", "Chest pain");
            addPatient("Hina Raza", "7", "Female", "0345-5555555", "Fever");
            assignDoctor(4, 1);
            assignDoctor(5, 3);
        } catch (HospitalException e) {
            throw new IllegalStateException(e);
        }
    }
}
