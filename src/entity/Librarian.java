package entity;

/**
 * @author Ng Chi Hao
 * Description: Entity class representing a librarian user.
 */

public class Librarian extends User {

    private String level; 

    public Librarian(String id, String name, String level) {
        super(id, name);
        this.level = level;
    }

    public Librarian(String id, String name) {
        this(id, name, "Normal");
    }

    @Override
    public String getRole() {
        return "Librarian";
    }

    @Override
    public String getDisplayInfo() {
        return String.format("Level: %s", level);
    }

    @Override
    public String toFileString() {
        return getId() + "|" + getName() + "|" + level;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public boolean isSuperLibrarian() {
        return "Super".equalsIgnoreCase(level);
    }
}