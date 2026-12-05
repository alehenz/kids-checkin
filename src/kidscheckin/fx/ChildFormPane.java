package kidscheckin.fx;

import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import kidscheckin.model.Child;
import kidscheckin.model.ChildForm;

/**
 * Reusable child form: the UI side of "Enter child care info", used by both the
 * parent's Register child screen and the volunteer's counter registration.
 */
class ChildFormPane extends GridPane {

    private final TextField firstName = new TextField();
    private final TextField lastName = new TextField();
    private final DatePicker dob = Ui.datePicker();
    private final TextField school = new TextField();
    private final CheckBox walking = new CheckBox("Walking");
    private final TextField allergies = new TextField();
    private final TextField disability = new TextField();
    private final TextArea careNotes = new TextArea();

    ChildFormPane() {
        GridPane f = Ui.form();
        setHgap(f.getHgap());
        setVgap(f.getVgap());
        getColumnConstraints().addAll(f.getColumnConstraints());
        walking.setSelected(true);
        careNotes.setPrefRowCount(3);
        careNotes.setWrapText(true);
        allergies.setPromptText("Printed in full on the child's tag");
        disability.setPromptText("Shown to volunteers only, never printed");
        Ui.field(this, 0, "First name", firstName);
        Ui.field(this, 1, "Last name", lastName);
        Ui.field(this, 2, "Date of birth", dob);
        Ui.field(this, 3, "School", school);
        Ui.field(this, 4, "", walking);
        Ui.field(this, 5, "Allergies", allergies);
        Ui.field(this, 6, "Disability / needs", disability);
        Ui.field(this, 7, "Care notes", careNotes);
    }

    ChildForm getForm() {
        ChildForm f = new ChildForm();
        f.firstName = firstName.getText();
        f.lastName = lastName.getText();
        f.dob = Ui.dateOf(dob, "Date of birth");
        f.school = school.getText();
        f.walking = walking.isSelected();
        f.allergies = allergies.getText();
        f.disability = disability.getText();
        f.careNotes = careNotes.getText();
        return f;
    }

    void setChild(Child c) {
        firstName.setText(c.getFirstName());
        lastName.setText(c.getLastName());
        dob.setValue(c.getDob());
        dob.getEditor().setText(c.getDob().toString());
        school.setText(nz(c.getSchool()));
        walking.setSelected(c.isWalking());
        allergies.setText(nz(c.getAllergies()));
        disability.setText(nz(c.getDisability()));
        careNotes.setText(nz(c.getCareNotes()));
    }

    void clear() {
        firstName.clear();
        lastName.clear();
        dob.setValue(null);
        dob.getEditor().clear();
        school.clear();
        walking.setSelected(true);
        allergies.clear();
        disability.clear();
        careNotes.clear();
    }

    void setLastName(String last) {
        lastName.setText(last);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
