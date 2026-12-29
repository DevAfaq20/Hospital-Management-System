package hospital;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Lightweight local file storage (UTF-8 CSV + Properties + plain text).
 * Saves doctors, patients, appointments, bill history, and ID counters
 * inside the "data" folder with no database or external libraries.
 */
public class DataStore {

    private static final String DOCTORS_FILE = "doctors.csv";
    private static final String PATIENTS_FILE = "patients.csv";
    private static final String APPOINTMENTS_FILE = "appointments.csv";
    private static final String BILLS_FILE = "bills.txt";
    private static final String NOTES_FILE = "notes.txt";
    private static final String META_FILE = "meta.properties";

    private static final String DOCTORS_HEADER = "id,name,age,gender,phone,specialization,consultationFee";
    private static final String PATIENTS_HEADER = "id,name,age,gender,phone,disease,assignedDoctorId,admitted,daysAdmitted";
    private static final String APPOINTMENTS_HEADER = "id,patientId,doctorId,date,reason,status";

    private static final String[] MANAGED_FILES = {
        PATIENTS_FILE, DOCTORS_FILE, APPOINTMENTS_FILE, BILLS_FILE, NOTES_FILE
    };

    public static String[] getManagedFileNames() {
        return MANAGED_FILES.clone();
    }

    private final Path dataDir;

    public DataStore() {
        this(Paths.get("data"));
    }

    public DataStore(Path dataDir) {
        this.dataDir = dataDir;
    }

    public Path getDataDir() {
        return dataDir;
    }

    /** Returns true if previously saved data files exist on disk. */
    public boolean hasSavedData() {
        return Files.exists(dataDir.resolve(DOCTORS_FILE))
                || Files.exists(dataDir.resolve(PATIENTS_FILE))
                || Files.exists(dataDir.resolve(APPOINTMENTS_FILE))
                || Files.exists(dataDir.resolve(BILLS_FILE))
                || Files.exists(dataDir.resolve(META_FILE));
    }

    /** Container holding loaded state and ID sequence counters. */
    public static class Snapshot {
        public final List<Doctor> doctors = new ArrayList<>();
        public final List<Patient> patients = new ArrayList<>();
        public final List<Appointment> appointments = new ArrayList<>();
        public final List<String> billHistory = new ArrayList<>();
        public int personSeq = 1;
        public int appointmentSeq = 1;
        public int billSeq = 1;
    }

    /** Loads all saved records from disk into a Snapshot. */
    public Snapshot load() throws IOException {
        Snapshot snap = new Snapshot();
        Map<Integer, Doctor> doctorMap = new HashMap<>();
        Map<Integer, Patient> patientMap = new HashMap<>();

        int maxPersonId = 0;
        int maxAppointmentId = 0;

        Path doctorsPath = dataDir.resolve(DOCTORS_FILE);
        if (Files.exists(doctorsPath)) {
            List<String> lines = Files.readAllLines(doctorsPath, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                if (line.isEmpty()) continue;
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 7) continue;
                try {
                    int id = Integer.parseInt(cols.get(0));
                    String name = cols.get(1);
                    int age = Integer.parseInt(cols.get(2));
                    String gender = cols.get(3);
                    String phone = cols.get(4);
                    String specialization = cols.get(5);
                    double fee = Double.parseDouble(cols.get(6));
                    Doctor d = new Doctor(id, name, age, gender, phone, specialization, fee);
                    snap.doctors.add(d);
                    doctorMap.put(id, d);
                    if (id > maxPersonId) maxPersonId = id;
                } catch (NumberFormatException ignored) {
                    System.err.println("Skipping invalid doctor row: " + line);
                }
            }
        }

        Path patientsPath = dataDir.resolve(PATIENTS_FILE);
        if (Files.exists(patientsPath)) {
            List<String> lines = Files.readAllLines(patientsPath, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                if (line.isEmpty()) continue;
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 9) continue;
                try {
                    int id = Integer.parseInt(cols.get(0));
                    String name = cols.get(1);
                    int age = Integer.parseInt(cols.get(2));
                    String gender = cols.get(3);
                    String phone = cols.get(4);
                    String disease = cols.get(5);
                    String doctorIdText = cols.get(6).trim();
                    boolean admitted = Boolean.parseBoolean(cols.get(7));
                    int days = Integer.parseInt(cols.get(8));

                    Patient p = new Patient(id, name, age, gender, phone, disease);
                    if (!doctorIdText.isEmpty()) {
                        int doctorId = Integer.parseInt(doctorIdText);
                        Doctor assigned = doctorMap.get(doctorId);
                        if (assigned != null) p.setAssignedDoctor(assigned);
                    }
                    if (admitted && days > 0) {
                        p.admit(days);
                    }
                    snap.patients.add(p);
                    patientMap.put(id, p);
                    if (id > maxPersonId) maxPersonId = id;
                } catch (NumberFormatException ignored) {
                    System.err.println("Skipping invalid patient row: " + line);
                }
            }
        }

        Path appointmentsPath = dataDir.resolve(APPOINTMENTS_FILE);
        if (Files.exists(appointmentsPath)) {
            List<String> lines = Files.readAllLines(appointmentsPath, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                if (line.isEmpty()) continue;
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 6) continue;
                try {
                    int id = Integer.parseInt(cols.get(0));
                    Patient p = patientMap.get(Integer.parseInt(cols.get(1)));
                    Doctor d = doctorMap.get(Integer.parseInt(cols.get(2)));
                    if (p == null || d == null) continue;
                    LocalDate date = LocalDate.parse(cols.get(3));
                    String reason = cols.get(4);
                    Appointment.Status status = Appointment.Status.valueOf(cols.get(5));
                    Appointment a = new Appointment(id, p, d, date, reason);
                    a.setStatus(status);
                    snap.appointments.add(a);
                    if (id > maxAppointmentId) maxAppointmentId = id;
                } catch (IllegalArgumentException | DateTimeParseException ignored) {
                    System.err.println("Skipping invalid appointment row: " + line);
                }
            }
        }

        Path billsPath = dataDir.resolve(BILLS_FILE);
        if (Files.exists(billsPath)) {
            for (String line : Files.readAllLines(billsPath, StandardCharsets.UTF_8)) {
                if (!line.trim().isEmpty()) {
                    snap.billHistory.add(line);
                }
            }
        }

        snap.personSeq = maxPersonId + 1;
        snap.appointmentSeq = maxAppointmentId + 1;
        snap.billSeq = snap.billHistory.size() + 1;

        Path metaPath = dataDir.resolve(META_FILE);
        if (Files.exists(metaPath)) {
            Properties props = new Properties();
            try (java.io.Reader reader = Files.newBufferedReader(metaPath, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
            snap.personSeq = Math.max(snap.personSeq, parsePositiveInt(props.getProperty("personSeq"), 1));
            snap.appointmentSeq = Math.max(snap.appointmentSeq, parsePositiveInt(props.getProperty("appointmentSeq"), 1));
            snap.billSeq = Math.max(snap.billSeq, parsePositiveInt(props.getProperty("billSeq"), 1));
        }

        return snap;
    }

    /** Saves all current hospital records and ID counters to disk. */
    public void save(List<Doctor> doctors, List<Patient> patients, List<Appointment> appointments,
                     List<String> billHistory, int personSeq, int appointmentSeq, int billSeq)
            throws IOException {
        Files.createDirectories(dataDir);

        List<String> doctorLines = new ArrayList<>();
        doctorLines.add(DOCTORS_HEADER);
        for (Doctor d : doctors) {
            doctorLines.add(toCsvLine(
                    String.valueOf(d.getId()),
                    d.getName(),
                    String.valueOf(d.getAge()),
                    d.getGender(),
                    d.getPhone(),
                    d.getSpecialization(),
                    String.valueOf(d.getConsultationFee())
            ));
        }
        writeLinesSafely(dataDir.resolve(DOCTORS_FILE), doctorLines);

        List<String> patientLines = new ArrayList<>();
        patientLines.add(PATIENTS_HEADER);
        for (Patient p : patients) {
            String doctorId = p.getAssignedDoctor() == null ? "" : String.valueOf(p.getAssignedDoctor().getId());
            patientLines.add(toCsvLine(
                    String.valueOf(p.getId()),
                    p.getName(),
                    String.valueOf(p.getAge()),
                    p.getGender(),
                    p.getPhone(),
                    p.getDisease(),
                    doctorId,
                    String.valueOf(p.isAdmitted()),
                    String.valueOf(p.getDaysAdmitted())
            ));
        }
        writeLinesSafely(dataDir.resolve(PATIENTS_FILE), patientLines);

        List<String> apptLines = new ArrayList<>();
        apptLines.add(APPOINTMENTS_HEADER);
        for (Appointment a : appointments) {
            apptLines.add(toCsvLine(
                    String.valueOf(a.getId()),
                    String.valueOf(a.getPatient().getId()),
                    String.valueOf(a.getDoctor().getId()),
                    a.getDate().toString(),
                    a.getReason(),
                    a.getStatus().name()
            ));
        }
        writeLinesSafely(dataDir.resolve(APPOINTMENTS_FILE), apptLines);

        List<String> billLines = new ArrayList<>();
        for (String b : billHistory) {
            billLines.add(sanitizeSingleLine(b));
        }
        writeLinesSafely(dataDir.resolve(BILLS_FILE), billLines);

        List<String> metaLines = new ArrayList<>();
        metaLines.add("# Hospital Management System sequence counters");
        metaLines.add("personSeq=" + personSeq);
        metaLines.add("appointmentSeq=" + appointmentSeq);
        metaLines.add("billSeq=" + billSeq);
        writeLinesSafely(dataDir.resolve(META_FILE), metaLines);
    }

    // --------------------------------------------------- direct file manager
    private Path resolveManaged(String fileName) throws IOException {
        for (String allowed : MANAGED_FILES) {
            if (allowed.equals(fileName)) {
                Files.createDirectories(dataDir);
                return dataDir.resolve(allowed);
            }
        }
        throw new IOException("Unsupported data file: " + fileName);
    }

    /** READ: reads full UTF-8 content of a managed data file. */
    public String readFileText(String fileName) throws IOException {
        Path path = resolveManaged(fileName);
        if (!Files.exists(path)) {
            String header = defaultHeader(fileName);
            return header.isEmpty() ? "" : header + System.lineSeparator();
        }
        byte[] bytes = Files.readAllBytes(path);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** WRITE: overwrites a managed data file safely with new UTF-8 content. */
    public void writeFileText(String fileName, String content) throws IOException {
        Path path = resolveManaged(fileName);
        String text = content == null ? "" : content;
        String[] rawLines = text.split("\\r?\\n", -1);
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < rawLines.length; i++) {
            if (i == rawLines.length - 1 && rawLines[i].isEmpty()) continue;
            lines.add(rawLines[i]);
        }
        writeLinesSafely(path, lines);
    }

    /** APPEND: adds one new line to the end of a managed data file. */
    public void appendFileLine(String fileName, String line) throws IOException {
        Path path = resolveManaged(fileName);
        List<String> lines = new ArrayList<>();
        if (Files.exists(path)) {
            lines.addAll(Files.readAllLines(path, StandardCharsets.UTF_8));
        } else {
            String header = defaultHeader(fileName);
            if (!header.isEmpty()) lines.add(header);
        }
        lines.add(sanitizeSingleLine(line));
        writeLinesSafely(path, lines);
    }

    /** DELETE/CLEAR: removes all entries from a managed file (keeps CSV header). */
    public void clearManagedFile(String fileName) throws IOException {
        Path path = resolveManaged(fileName);
        List<String> lines = new ArrayList<>();
        String header = defaultHeader(fileName);
        if (!header.isEmpty()) lines.add(header);
        writeLinesSafely(path, lines);
    }

    private static String defaultHeader(String fileName) {
        if (DOCTORS_FILE.equals(fileName)) return DOCTORS_HEADER;
        if (PATIENTS_FILE.equals(fileName)) return PATIENTS_HEADER;
        if (APPOINTMENTS_FILE.equals(fileName)) return APPOINTMENTS_HEADER;
        return "";
    }

    // -------------------------------------------------------- file helpers
    private void writeLinesSafely(Path target, List<String> lines) throws IOException {
        Path tmp = dataDir.resolve(target.getFileName().toString() + ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static int parsePositiveInt(String text, int fallback) {
        if (text == null) return fallback;
        try {
            int val = Integer.parseInt(text.trim());
            return val > 0 ? val : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String sanitizeSingleLine(String value) {
        if (value == null) return "";
        return value.replace('\r', ' ').replace('\n', ' ');
    }

    private static String toCsvLine(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            String f = sanitizeSingleLine(fields[i]);
            boolean needsQuotes = f.indexOf(',') >= 0 || f.indexOf('"') >= 0
                    || (!f.isEmpty() && (f.charAt(0) == ' ' || f.charAt(f.length() - 1) == ' '));
            if (needsQuotes) {
                sb.append('"').append(f.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(f);
            }
        }
        return sb.toString();
    }

    private static List<String> parseCsvLine(String line) {
        List<String> cols = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    cols.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        cols.add(current.toString());
        return cols;
    }
}
