package hospital;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/** Main window of the Hospital Management System (3D animated Swing UI). */
public class MainFrame extends JFrame {

    private final HospitalService service = new HospitalService();

    // static centered header & animated tabs
    private final UI3D.HeaderPanel headerPanel = new UI3D.HeaderPanel();
    private final UI3D.AnimatedTabbedPane3D tabs = new UI3D.AnimatedTabbedPane3D();

    // table models
    private final DefaultTableModel patientModel = model("ID", "Name", "Age", "Gender", "Phone", "Disease", "Doctor", "Status");
    private final DefaultTableModel doctorModel = model("ID", "Name", "Age", "Gender", "Phone", "Specialization", "Fee (Rs.)");
    private final DefaultTableModel apptModel = model("ID", "Patient", "Doctor", "Date", "Reason", "Status");

    private final JTable patientTable = new JTable(patientModel);
    private final JTable doctorTable = new JTable(doctorModel);
    private final JTable apptTable = new JTable(apptModel);

    // Photographic dashboard cards (matching reference layout)
    private final UI3D.PhotoFeatureCard cardDoctors = new UI3D.PhotoFeatureCard(
            "Total Doctors", "doctors.jpg", UI3D.OCEAN, 0, () -> tabs.selectTab(2));
    private final UI3D.PhotoFeatureCard cardPatients = new UI3D.PhotoFeatureCard(
            "Total Patients", "patients.jpg", UI3D.TEAL_BLUE, 80, () -> tabs.selectTab(1));
    private final UI3D.PhotoFeatureCard cardAdmitted = new UI3D.PhotoFeatureCard(
            "Admitted Patients", "admitted.jpg", UI3D.STEEL, 160, () -> tabs.selectTab(1));
    private final UI3D.PhotoFeatureCard cardAppointments = new UI3D.PhotoFeatureCard(
            "Appointments", "appointments.jpg", UI3D.MIST, 240, () -> tabs.selectTab(3));

    // patient form
    private final JTextField pName = new JTextField();
    private final JTextField pAge = new JTextField();
    private final JComboBox<String> pGender = new JComboBox<>(new String[]{"Male", "Female", "Other"});
    private final JTextField pPhone = new JTextField();
    private final JTextField pDisease = new JTextField();
    private final JTextField pSearch = new JTextField();
    private final JComboBox<Doctor> pDoctorBox = new JComboBox<>();
    private final JTextField pDays = new JTextField("1");

    // doctor form
    private final JTextField dName = new JTextField();
    private final JTextField dAge = new JTextField();
    private final JComboBox<String> dGender = new JComboBox<>(new String[]{"Male", "Female", "Other"});
    private final JTextField dPhone = new JTextField();
    private final JTextField dSpec = new JTextField();
    private final JTextField dFee = new JTextField();

    // appointment form
    private final JComboBox<Patient> aPatientBox = new JComboBox<>();
    private final JComboBox<Doctor> aDoctorBox = new JComboBox<>();
    private final JTextField aDate = new JTextField(LocalDate.now().toString());
    private final JTextField aReason = new JTextField();

    // billing
    private final JComboBox<Patient> bPatientBox = new JComboBox<>();
    private final JTextArea billPreview = new JTextArea();
    private final JTextArea billHistoryArea = new JTextArea();

    // data files / database manager
    private final JComboBox<String> fSelector = new JComboBox<>(DataStore.getManagedFileNames());
    private final JTextArea fEditor = new JTextArea();
    private final JTextField fAppendField = new JTextField();
    private final JLabel fStatusLabel = new JLabel();
    private final JLabel dashStatusLabel = new JLabel("", SwingConstants.CENTER);
    private JButton fModeBtn;

    public MainFrame() {
        super("Hospital Management System");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1080, 680);
        setMinimumSize(new Dimension(880, 560));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UI3D.BG);

        tabs.addTab("Dashboard", buildDashboard());
        tabs.addTab("Patients", buildPatientsTab());
        tabs.addTab("Doctors", buildDoctorsTab());
        tabs.addTab("Appointments", buildAppointmentsTab());
        tabs.addTab("Billing", buildBillingTab());
        tabs.addTab("Data Files", buildDataFilesTab());
        tabs.setOnTabChanged(() -> {
            if (tabs.getSelectedIndex() == 0) {
                triggerDashboardPopIn();
            } else if (tabs.getSelectedIndex() == 5) {
                loadSelectedFileIntoEditor();
                updateStorageStatus();
            }
        });

        add(headerPanel, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                handleWindowClose();
            }
        });

        refreshAll();
        loadSelectedFileIntoEditor();
    }

    private void handleWindowClose() {
        if (service.hasUnsavedChanges()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "You have unsaved temporary changes.\nSave them to data/ before closing?",
                    "Unsaved Changes",
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.CANCEL_OPTION || choice == JOptionPane.CLOSED_OPTION) {
                return;
            }
            if (choice == JOptionPane.YES_OPTION) {
                try {
                    service.saveNow();
                } catch (HospitalException ex) {
                    error(ex);
                    return;
                }
            }
        }
        headerPanel.stop();
        tabs.stop();
        cardDoctors.stop();
        cardPatients.stop();
        cardAdmitted.stop();
        cardAppointments.stop();
        dispose();
        System.exit(0);
    }

    // =========================================================== dashboard
    private JPanel buildDashboard() {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBackground(UI3D.BG);
        root.setBorder(BorderFactory.createEmptyBorder(18, 28, 16, 28));

        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);
        grid.add(cardDoctors);
        grid.add(cardPatients);
        grid.add(cardAdmitted);
        grid.add(cardAppointments);

        dashStatusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        dashStatusLabel.setForeground(UI3D.NAVY);

        root.add(grid, BorderLayout.CENTER);
        root.add(dashStatusLabel, BorderLayout.SOUTH);
        return root;
    }

    private void triggerDashboardPopIn() {
        cardDoctors.triggerEntrance();
        cardPatients.triggerEntrance();
        cardAdmitted.triggerEntrance();
        cardAppointments.triggerEntrance();
    }

    // ============================================================ patients
    private JPanel buildPatientsTab() {
        JPanel form = formPanel("Patient Details");
        addRow(form, "Name", pName);
        addRow(form, "Age", pAge);
        addRow(form, "Gender", pGender);
        addRow(form, "Phone", pPhone);
        addRow(form, "Disease", pDisease);

        JButton add = button("Add", UI3D.PRIMARY);
        add.addActionListener(e -> {
            try {
                service.addPatient(pName.getText(), pAge.getText(), (String) pGender.getSelectedItem(),
                        pPhone.getText(), pDisease.getText());
                clear(pName, pAge, pPhone, pDisease);
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        JButton update = button("Update", UI3D.SECONDARY);
        update.addActionListener(e -> {
            Integer id = selectedId(patientTable);
            if (id == null) return;
            try {
                service.updatePatient(id, pName.getText(), pAge.getText(),
                        (String) pGender.getSelectedItem(), pPhone.getText(), pDisease.getText());
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        JButton delete = button("Delete", UI3D.DANGER);
        delete.addActionListener(e -> {
            Integer id = selectedId(patientTable);
            if (id == null) return;
            try {
                service.deletePatient(id);
                clear(pName, pAge, pPhone, pDisease);
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        JButton clearBtn = button("Clear", UI3D.STEEL);
        clearBtn.addActionListener(e -> {
            clear(pName, pAge, pPhone, pDisease);
            patientTable.clearSelection();
        });

        addRow(form, "Save Record", pair(add, update));
        addRow(form, "Remove / Reset", pair(delete, clearBtn));

        patientTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = patientTable.getSelectedRow();
            if (row < 0) return;
            pName.setText(String.valueOf(patientModel.getValueAt(row, 1)));
            pAge.setText(String.valueOf(patientModel.getValueAt(row, 2)));
            pGender.setSelectedItem(String.valueOf(patientModel.getValueAt(row, 3)));
            pPhone.setText(String.valueOf(patientModel.getValueAt(row, 4)));
            pDisease.setText(String.valueOf(patientModel.getValueAt(row, 5)));
        });
        addRow(form, "Assign doctor", pDoctorBox);
        JButton assign = button("Assign Doctor", UI3D.SECONDARY);
        assign.addActionListener(e -> {
            Integer id = selectedId(patientTable);
            Doctor d = (Doctor) pDoctorBox.getSelectedItem();
            if (id == null || d == null) return;
            try {
                service.assignDoctor(id, d.getId());
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        addRow(form, "", assign);
        addRow(form, "Days to admit", pDays);
        JButton admit = button("Admit Patient", UI3D.PRIMARY_DARK);
        admit.addActionListener(e -> {
            Integer id = selectedId(patientTable);
            if (id == null) return;
            try {
                service.admitPatient(id, pDays.getText());
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        addRow(form, "", admit);

        JPanel search = new JPanel(new BorderLayout(8, 6));
        search.setOpaque(false);
        JLabel sLbl = new JLabel("Search (name / disease / ID): ");
        sLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        sLbl.setForeground(UI3D.TEXT_DARK);
        search.add(sLbl, BorderLayout.WEST);
        search.add(pSearch, BorderLayout.CENTER);
        JButton go = button("Search", UI3D.SECONDARY);
        go.addActionListener(e -> refreshPatients());
        search.add(go, BorderLayout.EAST);

        return tabLayout(form, search, patientTable);
    }

    // ============================================================= doctors
    private JPanel buildDoctorsTab() {
        JPanel form = formPanel("Doctor Details");
        addRow(form, "Name", dName);
        addRow(form, "Age", dAge);
        addRow(form, "Gender", dGender);
        addRow(form, "Phone", dPhone);
        addRow(form, "Specialization", dSpec);
        addRow(form, "Fee (Rs.)", dFee);

        JButton add = button("Add", UI3D.PRIMARY);
        add.addActionListener(e -> {
            try {
                service.addDoctor(dName.getText(), dAge.getText(), (String) dGender.getSelectedItem(),
                        dPhone.getText(), dSpec.getText(), dFee.getText());
                clear(dName, dAge, dPhone, dSpec, dFee);
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        JButton update = button("Update", UI3D.SECONDARY);
        update.addActionListener(e -> {
            Integer id = selectedId(doctorTable);
            if (id == null) return;
            try {
                service.updateDoctor(id, dName.getText(), dAge.getText(),
                        (String) dGender.getSelectedItem(), dPhone.getText(), dSpec.getText(), dFee.getText());
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        JButton delete = button("Delete", UI3D.DANGER);
        delete.addActionListener(e -> {
            Integer id = selectedId(doctorTable);
            if (id == null) return;
            try {
                service.deleteDoctor(id);
                clear(dName, dAge, dPhone, dSpec, dFee);
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        JButton clearBtn = button("Clear", UI3D.STEEL);
        clearBtn.addActionListener(e -> {
            clear(dName, dAge, dPhone, dSpec, dFee);
            doctorTable.clearSelection();
        });
        addRow(form, "Save Record", pair(add, update));
        addRow(form, "Remove / Reset", pair(delete, clearBtn));

        doctorTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = doctorTable.getSelectedRow();
            if (row < 0) return;
            dName.setText(String.valueOf(doctorModel.getValueAt(row, 1)));
            dAge.setText(String.valueOf(doctorModel.getValueAt(row, 2)));
            dGender.setSelectedItem(String.valueOf(doctorModel.getValueAt(row, 3)));
            dPhone.setText(String.valueOf(doctorModel.getValueAt(row, 4)));
            dSpec.setText(String.valueOf(doctorModel.getValueAt(row, 5)));
            dFee.setText(String.valueOf(doctorModel.getValueAt(row, 6)));
        });

        JLabel title = new JLabel("Registered doctors");
        title.setFont(new Font("SansSerif", Font.BOLD, 13));
        title.setForeground(UI3D.TEXT_DARK);
        return tabLayout(form, title, doctorTable);
    }

    // =========================================================== appointments
    private JPanel buildAppointmentsTab() {
        JPanel form = formPanel("Book Appointment");
        addRow(form, "Patient", aPatientBox);
        addRow(form, "Doctor", aDoctorBox);
        addRow(form, "Date (yyyy-MM-dd)", aDate);
        addRow(form, "Reason", aReason);

        JButton book = button("Book Appointment", UI3D.PRIMARY);
        book.addActionListener(e -> {
            Patient p = (Patient) aPatientBox.getSelectedItem();
            Doctor d = (Doctor) aDoctorBox.getSelectedItem();
            if (p == null || d == null) {
                JOptionPane.showMessageDialog(this, "Add at least one patient and one doctor first.");
                return;
            }
            try {
                service.bookAppointment(p.getId(), d.getId(), aDate.getText(), aReason.getText());
                aReason.setText("");
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        JButton complete = button("Mark Completed", UI3D.SECONDARY);
        complete.addActionListener(e -> changeStatus(Appointment.Status.COMPLETED));
        JButton cancel = button("Cancel", UI3D.STEEL);
        cancel.addActionListener(e -> changeStatus(Appointment.Status.CANCELLED));
        JButton delete = button("Delete", UI3D.DANGER);
        delete.addActionListener(e -> {
            Integer id = selectedId(apptTable);
            if (id == null) return;
            try {
                service.deleteAppointment(id);
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        addRow(form, "", book);
        addRow(form, "", complete);
        addRow(form, "Status / Remove", pair(cancel, delete));

        JLabel title = new JLabel("All appointments");
        title.setFont(new Font("SansSerif", Font.BOLD, 13));
        title.setForeground(UI3D.TEXT_DARK);
        return tabLayout(form, title, apptTable);
    }

    private void changeStatus(Appointment.Status status) {
        Integer id = selectedId(apptTable);
        if (id == null) return;
        try {
            service.updateAppointment(id, status);
            refreshAll();
        } catch (HospitalException ex) {
            error(ex);
        }
    }

    // ============================================================== billing
    private JPanel buildBillingTab() {
        billPreview.setEditable(false);
        billPreview.setFont(new Font("Monospaced", Font.PLAIN, 14));
        billPreview.setBackground(UI3D.CARD);
        billPreview.setForeground(UI3D.TEXT_DARK);
        billPreview.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        billHistoryArea.setEditable(false);
        billHistoryArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        billHistoryArea.setBackground(UI3D.CARD);
        billHistoryArea.setForeground(UI3D.TEXT_DARK);
        billHistoryArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        UI3D.RoundedCardPanel topCard = new UI3D.RoundedCardPanel(UI3D.CARD);
        topCard.setLayout(new BorderLayout(10, 8));
        topCard.setBorder(BorderFactory.createEmptyBorder(12, 16, 14, 16));

        JLabel selectLbl = new JLabel("Select patient: ");
        selectLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        selectLbl.setForeground(UI3D.TEXT_DARK);
        topCard.add(selectLbl, BorderLayout.WEST);
        topCard.add(bPatientBox, BorderLayout.CENTER);

        JButton preview = button("Preview Bill", UI3D.SECONDARY);
        preview.addActionListener(e -> showBillPreview());
        JButton discharge = button("Discharge & Generate Bill", UI3D.PRIMARY_DARK);
        discharge.addActionListener(e -> {
            Patient p = (Patient) bPatientBox.getSelectedItem();
            if (p == null) return;
            try {
                double total = service.dischargePatient(p.getId());
                JOptionPane.showMessageDialog(this,
                        p.getName() + " discharged.\nTotal bill: " + String.format("Rs. %,.2f", total));
                refreshAll();
            } catch (HospitalException ex) {
                error(ex);
            }
        });
        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(preview);
        buttons.add(discharge);
        topCard.add(buttons, BorderLayout.EAST);

        JPanel center = new JPanel(new GridLayout(2, 1, 12, 12));
        center.setOpaque(false);
        center.add(wrapCardScroll(billPreview, "Current bill"));
        center.add(wrapCardScroll(billHistoryArea, "Bill history"));

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(UI3D.BG);
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.add(topCard, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        bPatientBox.addActionListener(e -> showBillPreview());
        return root;
    }

    private UI3D.RoundedCardPanel wrapCardScroll(Component inner, String title) {
        UI3D.RoundedCardPanel card = new UI3D.RoundedCardPanel(UI3D.CARD);
        card.setLayout(new BorderLayout(6, 6));
        card.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        JLabel hdr = new JLabel(title);
        hdr.setFont(new Font("SansSerif", Font.BOLD, 13));
        hdr.setForeground(UI3D.PRIMARY_DARK);
        JScrollPane sp = new JScrollPane(inner);
        sp.setBorder(BorderFactory.createLineBorder(UI3D.CARD_BORDER));
        card.add(hdr, BorderLayout.NORTH);
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    private void showBillPreview() {
        Patient p = (Patient) bPatientBox.getSelectedItem();
        if (p == null) {
            billPreview.setText("No patient selected.");
            return;
        }
        // POLYMORPHISM: both objects are used through the Billable interface
        Billable doctorPart = p.getAssignedDoctor();
        StringBuilder sb = new StringBuilder();
        sb.append("Patient        : ").append(p.getName()).append('\n');
        sb.append("Doctor         : ").append(p.getAssignedDoctor() == null ? "Not assigned" : p.getAssignedDoctor()).append('\n');
        sb.append("Doctor charges : ").append(doctorPart == null ? "Rs. 0.00" : doctorPart.formattedCharge()).append('\n');
        sb.append("Days admitted  : ").append(p.getDaysAdmitted()).append('\n');
        sb.append("Room charges   : ").append(String.format("Rs. %,.2f", p.getRoomCharges())).append('\n');
        sb.append("------------------------------------\n");
        sb.append("TOTAL          : ").append(p.formattedCharge()).append('\n');
        billPreview.setText(sb.toString());
        billPreview.setCaretPosition(0);
    }

    // =============================================================== helpers
    private static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    private JPanel formPanel(String title) {
        UI3D.RoundedCardPanel card = new UI3D.RoundedCardPanel(UI3D.CARD);
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(BorderFactory.createEmptyBorder(10, 14, 13, 14));

        JLabel hdr = new JLabel(title);
        hdr.setFont(new Font("SansSerif", Font.BOLD, 14));
        hdr.setForeground(UI3D.PRIMARY_DARK);
        card.add(hdr, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 5));
        fields.setOpaque(false);
        card.add(fields, BorderLayout.CENTER);
        card.putClientProperty("fields", fields);
        return card;
    }

    private void addRow(JPanel form, String label, Component c) {
        JPanel fields = (JPanel) form.getClientProperty("fields");
        JLabel l = new JLabel(label);
        l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        l.setForeground(UI3D.TEXT_DARK);
        if (c instanceof JComboBox) {
            c.setPreferredSize(new Dimension(150, 26));
        }
        fields.add(l);
        fields.add(c);
    }

    private JButton button(String text, Color color) {
        return new UI3D.Button3D(text, color);
    }

    /** Standard layout: rounded 3D form card on the left, styled table card on the right. */
    private JPanel tabLayout(JPanel form, Component topBar, JTable table) {
        styleTable(table);
        setColumnWidths(table);

        // Keep combo boxes and buttons neatly inside the fixed left form card
        form.setMaximumSize(new Dimension(348, Integer.MAX_VALUE));
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(348, 0));
        left.add(form, BorderLayout.NORTH);

        UI3D.RoundedCardPanel right = new UI3D.RoundedCardPanel(UI3D.CARD);
        right.setLayout(new BorderLayout(8, 8));
        right.setBorder(BorderFactory.createEmptyBorder(12, 14, 14, 14));
        right.add(topBar, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UI3D.CARD_BORDER));
        scroll.getViewport().setBackground(UI3D.CARD);
        right.add(scroll, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(UI3D.BG);
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 14, 14));
        root.add(left, BorderLayout.WEST);
        root.add(right, BorderLayout.CENTER);
        return root;
    }

    private void setColumnWidths(JTable table) {
        if (table == patientTable) {
            int[] widths = {36, 94, 48, 64, 108, 90, 158, 86};
            for (int i = 0; i < widths.length; i++) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
        } else if (table == doctorTable) {
            int[] widths = {38, 118, 42, 60, 104, 116, 78};
            for (int i = 0; i < widths.length; i++) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
        }
    }

    private void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(UI3D.ICE);
        table.setSelectionForeground(UI3D.TEXT_DARK);
        table.setGridColor(new Color(209, 226, 238));
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(6, 1));

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setPreferredSize(new Dimension(0, 32));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val,
                    boolean sel, boolean focus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, sel, focus, row, col);
                lbl.setBackground(UI3D.OCEAN);
                lbl.setForeground(Color.WHITE);
                lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                lbl.setOpaque(true);
                return lbl;
            }
        });

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val,
                    boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, val, sel, focus, row, col);
                if (!sel) {
                    c.setBackground(row % 2 == 0 ? UI3D.CARD : UI3D.CARD_TINT);
                    c.setForeground(UI3D.TEXT_DARK);
                }
                if (c instanceof JLabel) {
                    ((JLabel) c).setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                }
                return c;
            }
        });
    }

    private Integer selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a row in the table first.");
            return null;
        }
        return (Integer) table.getModel().getValueAt(row, 0);
    }

    private void clear(JTextField... fields) {
        for (JTextField f : fields) f.setText("");
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ============================================================== refresh
    private JPanel pair(JButton left, JButton right) {
        JPanel p = new JPanel(new GridLayout(1, 2, 5, 0));
        p.setOpaque(false);
        p.add(left);
        p.add(right);
        return p;
    }

    // ============================================================ data files
    private JPanel buildDataFilesTab() {
        fEditor.setFont(new Font("Monospaced", Font.PLAIN, 13));
        fEditor.setBackground(UI3D.CARD);
        fEditor.setForeground(UI3D.TEXT_DARK);
        fEditor.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        // Top controls card
        UI3D.RoundedCardPanel top = new UI3D.RoundedCardPanel(UI3D.CARD);
        top.setLayout(new BorderLayout(8, 6));
        top.setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        topRow.setOpaque(false);
        JLabel fileLbl = new JLabel("File:");
        fileLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        fileLbl.setForeground(UI3D.NAVY);
        fSelector.setPreferredSize(new Dimension(150, 28));
        fSelector.addActionListener(e -> loadSelectedFileIntoEditor());

        fModeBtn = button("Auto-Save: ON", UI3D.OCEAN);
        fModeBtn.addActionListener(e -> {
            service.setAutoSave(!service.isAutoSave());
            fModeBtn.setText(service.isAutoSave() ? "Auto-Save: ON" : "Temp Mode (Manual)");
            updateStorageStatus();
        });

        JButton saveAllBtn = button("Save All Now", UI3D.NAVY);
        saveAllBtn.addActionListener(e -> {
            try {
                service.saveNow();
                loadSelectedFileIntoEditor();
                updateStorageStatus();
                JOptionPane.showMessageDialog(this, "All data saved to data/ folder.");
            } catch (HospitalException ex) {
                error(ex);
            }
        });

        JButton reloadBtn = button("Reload Disk", UI3D.SECONDARY);
        reloadBtn.addActionListener(e -> {
            try {
                service.reloadFromDisk();
                refreshAll();
                loadSelectedFileIntoEditor();
                JOptionPane.showMessageDialog(this, "Data reloaded from disk (unsaved temp changes discarded).");
            } catch (HospitalException ex) {
                error(ex);
            }
        });

        JButton openFolderBtn = button("Open Folder", UI3D.STEEL);
        openFolderBtn.addActionListener(e -> openDataFolder());

        topRow.add(fileLbl);
        topRow.add(fSelector);
        topRow.add(fModeBtn);
        topRow.add(saveAllBtn);
        topRow.add(reloadBtn);
        topRow.add(openFolderBtn);

        fStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        fStatusLabel.setForeground(UI3D.OCEAN);
        top.add(topRow, BorderLayout.CENTER);
        top.add(fStatusLabel, BorderLayout.SOUTH);

        // Center file editor card
        UI3D.RoundedCardPanel editorCard = wrapCardScroll(fEditor,
                "Local File Database Viewer / Editor  (data/*.csv, bills.txt, notes.txt)");

        // Bottom Read / Write / Append / Delete bar
        UI3D.RoundedCardPanel bottom = new UI3D.RoundedCardPanel(UI3D.CARD);
        bottom.setLayout(new BorderLayout(8, 8));
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));

        JLabel appendLbl = new JLabel("Append Line:");
        appendLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        appendLbl.setForeground(UI3D.NAVY);

        JButton readBtn = button("Read", UI3D.STEEL);
        readBtn.addActionListener(e -> loadSelectedFileIntoEditor());

        JButton writeBtn = button("Write (Save)", UI3D.OCEAN);
        writeBtn.addActionListener(e -> {
            String fileName = (String) fSelector.getSelectedItem();
            if (fileName == null) return;
            try {
                service.getDataStore().writeFileText(fileName, fEditor.getText());
                if (!"notes.txt".equals(fileName)) {
                    service.reloadFromDisk();
                    refreshAll();
                }
                loadSelectedFileIntoEditor();
                JOptionPane.showMessageDialog(this, fileName + " overwritten and saved.");
            } catch (IOException | HospitalException ex) {
                error(ex);
            }
        });

        JButton appendBtn = button("Append", UI3D.SECONDARY);
        appendBtn.addActionListener(e -> {
            String fileName = (String) fSelector.getSelectedItem();
            String line = fAppendField.getText();
            if (fileName == null) return;
            if (line == null || line.trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Type a line to append first.");
                return;
            }
            try {
                service.getDataStore().appendFileLine(fileName, line.trim());
                fAppendField.setText("");
                if (!"notes.txt".equals(fileName)) {
                    service.reloadFromDisk();
                    refreshAll();
                }
                loadSelectedFileIntoEditor();
            } catch (IOException | HospitalException ex) {
                error(ex);
            }
        });

        JButton clearFileBtn = button("Delete / Clear", UI3D.DANGER);
        clearFileBtn.addActionListener(e -> {
            String fileName = (String) fSelector.getSelectedItem();
            if (fileName == null) return;
            int ok = JOptionPane.showConfirmDialog(this,
                    "Clear all entries in " + fileName + "?\n(CSV headers will be kept.)",
                    "Confirm Clear", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.YES_OPTION) return;
            try {
                service.getDataStore().clearManagedFile(fileName);
                if (!"notes.txt".equals(fileName)) {
                    service.reloadFromDisk();
                    refreshAll();
                }
                loadSelectedFileIntoEditor();
            } catch (IOException | HospitalException ex) {
                error(ex);
            }
        });

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btnGroup.setOpaque(false);
        btnGroup.add(readBtn);
        btnGroup.add(writeBtn);
        btnGroup.add(appendBtn);
        btnGroup.add(clearFileBtn);

        bottom.add(appendLbl, BorderLayout.WEST);
        bottom.add(fAppendField, BorderLayout.CENTER);
        bottom.add(btnGroup, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(UI3D.BG);
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        root.add(top, BorderLayout.NORTH);
        root.add(editorCard, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        return root;
    }

    private void loadSelectedFileIntoEditor() {
        String fileName = (String) fSelector.getSelectedItem();
        if (fileName == null) return;
        try {
            fEditor.setText(service.getDataStore().readFileText(fileName));
            fEditor.setCaretPosition(0);
        } catch (IOException ex) {
            fEditor.setText("Error reading " + fileName + ": " + ex.getMessage());
        }
    }

    private void openDataFolder() {
        try {
            java.nio.file.Path dir = service.getDataStore().getDataDir().toAbsolutePath();
            java.nio.file.Files.createDirectories(dir);
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir.toFile());
            } else {
                JOptionPane.showMessageDialog(this, "Data folder: " + dir);
            }
        } catch (IOException ex) {
            error(ex);
        }
    }

    private void updateStorageStatus() {
        String mode = service.isAutoSave() ? "Auto-Save ON" : "Temporary Mode (Manual Save)";
        String dirty = service.hasUnsavedChanges() ? "  \u2022  Unsaved changes in memory!" : "  \u2022  Synced with data/";
        String path = service.getDataStore().getDataDir().toAbsolutePath().toString();
        fStatusLabel.setText(mode + dirty + "  |  Folder: " + path);
        fStatusLabel.setForeground(service.hasUnsavedChanges() ? UI3D.DANGER : UI3D.OCEAN);
        dashStatusLabel.setText("Click any card to open its section  \u2022  Local File DB (data/)  \u2022  " + mode + (service.hasUnsavedChanges() ? " (Unsaved!)" : ""));
    }

    private void refreshAll() {
        refreshPatients();

        doctorModel.setRowCount(0);
        for (Doctor d : service.getDoctors()) {
            doctorModel.addRow(new Object[]{d.getId(), d.getName(), d.getAge(), d.getGender(),
                d.getPhone(), d.getSpecialization(), d.getConsultationFee()});
        }

        apptModel.setRowCount(0);
        for (Appointment a : service.getAppointments()) {
            apptModel.addRow(new Object[]{a.getId(), a.getPatient().getName(), a.getDoctor().toString(),
                a.getDate(), a.getReason(), a.getStatus()});
        }

        fillCombos();
        updateDashboardCards();

        StringBuilder sb = new StringBuilder();
        for (String line : service.getBillHistory()) sb.append(line).append('\n');
        billHistoryArea.setText(sb.toString());
        showBillPreview();
        updateStorageStatus();
    }

    private void updateDashboardCards() {
        // Doctors
        Set<String> specs = new LinkedHashSet<>();
        double feeSum = 0;
        for (Doctor d : service.getDoctors()) {
            specs.add(d.getSpecialization());
            feeSum += d.getConsultationFee();
        }
        String docSub = specs.isEmpty() ? "Add doctors & specializations" : String.join(" \u2022 ", specs);
        if (docSub.length() > 38) docSub = specs.size() + " specializations active";
        String feeTag = service.getDoctors().isEmpty()
                ? "Doctors"
                : String.format("Active  \u2022  Avg Rs. %,.0f", feeSum / service.getDoctors().size());
        cardDoctors.setData(service.getDoctors().size(), docSub, feeTag);

        // Patients
        int admitted = 0;
        int totalDays = 0;
        for (Patient p : service.getPatients()) {
            if (p.isAdmitted()) {
                admitted++;
                totalDays += p.getDaysAdmitted();
            }
        }
        int outpatient = service.getPatients().size() - admitted;
        cardPatients.setData(service.getPatients().size(),
                outpatient + " Outpatient  \u2022  " + admitted + " Admitted",
                "Registered");

        // Admitted
        cardAdmitted.setData(admitted,
                String.format("Room rate: Rs. %,.0f / day", Patient.ROOM_RATE_PER_DAY),
                totalDays == 0 ? "Inpatients" : "Admitted  \u2022  " + totalDays + " days");

        // Appointments
        int scheduled = 0, completed = 0, cancelled = 0;
        for (Appointment a : service.getAppointments()) {
            if (a.getStatus() == Appointment.Status.SCHEDULED) scheduled++;
            else if (a.getStatus() == Appointment.Status.COMPLETED) completed++;
            else if (a.getStatus() == Appointment.Status.CANCELLED) cancelled++;
        }
        cardAppointments.setData(service.getAppointments().size(),
                scheduled + " Scheduled  \u2022  " + completed + " Completed  \u2022  " + cancelled + " Cancelled",
                "Booked");
    }

    private void refreshPatients() {
        patientModel.setRowCount(0);
        for (Patient p : service.searchPatients(pSearch.getText())) {
            patientModel.addRow(new Object[]{p.getId(), p.getName(), p.getAge(), p.getGender(), p.getPhone(),
                p.getDisease(), p.getAssignedDoctor() == null ? "-" : p.getAssignedDoctor().toString(),
                p.isAdmitted() ? "Admitted (" + p.getDaysAdmitted() + " days)" : "Outpatient"});
        }
    }

    private void fillCombos() {
        pDoctorBox.removeAllItems();
        aDoctorBox.removeAllItems();
        for (Doctor d : service.getDoctors()) {
            pDoctorBox.addItem(d);
            aDoctorBox.addItem(d);
        }
        aPatientBox.removeAllItems();
        bPatientBox.removeAllItems();
        for (Patient p : service.getPatients()) {
            aPatientBox.addItem(p);
            bPatientBox.addItem(p);
        }
    }
}
