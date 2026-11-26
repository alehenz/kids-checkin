package kidscheckin.model;

import java.time.LocalDate;

/** Data typed into a child form, before it becomes a saved Child. */
public class ChildForm {
    public String firstName;
    public String lastName;
    public LocalDate dob;
    public String school;
    public boolean walking = true;
    public String allergies;
    public String disability;
    public String careNotes;
}
