package kidscheckin.ui;

import javax.swing.JCheckBox;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import kidscheckin.model.Child;
import kidscheckin.model.ChildForm;

/**
 * Reusable child data form: the UI side of "Enter child care info", used by both
 * the parent's Register child screen and the volunteer's counter registration.
 */
public class ChildFormPanel extends Forms.Grid {

    private final JTextField firstName = new JTextField(16);
    private final JTextField lastName = new JTextField(16);
    private final JTextField dob = new JTextField(10);
    private final JTextField school = new JTextField(16);
    private final JCheckBox walking = new JCheckBox("Walking", true);
    private final JTextField allergies = new JTextField(24);
    private final JTextField disability = new JTextField(24);
    private final JTextArea careNotes = new JTextArea(3, 24);

    public ChildFormPanel() {
        careNotes.setLineWrap(true);
        careNotes.setWrapStyleWord(true);
        row("First name", firstName);
        row("Last name", lastName);
        row("Date of birth (YYYY-MM-DD)", dob);
        row("School", school);
        row("", walking);
        row("Allergies", allergies);
        row("Disability / special needs", disability);
        row("Care notes", new JScrollPane(careNotes));
    }

    public ChildForm getForm() {
        ChildForm f = new ChildForm();
        f.firstName = firstName.getText();
        f.lastName = lastName.getText();
        f.dob = Forms.date(dob.getText(), "Date of birth");
        f.school = school.getText();
        f.walking = walking.isSelected();
        f.allergies = allergies.getText();
        f.disability = disability.getText();
        f.careNotes = careNotes.getText();
        return f;
    }

    public void setChild(Child c) {
        firstName.setText(c.getFirstName());
        lastName.setText(c.getLastName());
        dob.setText(c.getDob().toString());
        school.setText(nz(c.getSchool()));
        walking.setSelected(c.isWalking());
        allergies.setText(nz(c.getAllergies()));
        disability.setText(nz(c.getDisability()));
        careNotes.setText(nz(c.getCareNotes()));
    }

    public void clear() {
        for (JTextField f : new JTextField[] {firstName, lastName, dob, school, allergies, disability}) {
            f.setText("");
        }
        careNotes.setText("");
        walking.setSelected(true);
    }

    public void setLastName(String last) {
        lastName.setText(last);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
