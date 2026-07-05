package entity;

/**
 * @author Ng Chi Hao
 * Description: Abstract base class representing a library user.
 */

public abstract class User {

    private String id;
    private String name;

    public User(String id, String name) {
        this.id = id;
        this.name = name;
    }
    
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public abstract String getRole();
    public abstract String getDisplayInfo(); 
    public abstract String toFileString();    

    @Override
    public String toString() {
        return id + " | " + name + " (" + getRole() + ")";
    }
}
