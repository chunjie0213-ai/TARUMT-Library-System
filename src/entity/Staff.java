package entity;

/**
 * @author Ng Chi Hao
 *         Description: Entity class representing a staff library member.
 */

public class Staff extends User {

    private String department;
    private String position;

    public Staff(String id, String name, String department, String position) {
        super(id, name);
        this.department = department;
        this.position = position;
    }

    @Override
    public String getRole() {
        return "Staff";
    }

    @Override
    public String getDisplayInfo() {
        return String.format("Department: %s \n  Position: %s", department, position);
    }

    @Override
    public String toFileString() {
        return getId() + "|" + getName() + "|" + department + "|" + position;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }
}