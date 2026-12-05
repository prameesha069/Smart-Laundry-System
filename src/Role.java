import java.awt.Color;

/** User roles (role-based access control). */
enum Role {
    ADMIN("Administrator", true, true),
    OPERATOR("Shift Operator", true, false),
    VIEWER("Auditor (read-only)", false, false);

    final String label;
    final boolean canControl;   // start / stop simulation, change scenario and speed, emergency stop
    final boolean canAdmin;     // view user accounts and the audit trail

    Role(String label, boolean canControl, boolean canAdmin) {
        this.label = label;
        this.canControl = canControl;
        this.canAdmin = canAdmin;
    }

    Color color() { return this == ADMIN ? Theme.AMBER : this == OPERATOR ? Theme.CYAN : Theme.VIOLET; }
}
