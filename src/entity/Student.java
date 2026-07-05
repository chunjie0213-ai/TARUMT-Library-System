package entity;

/**
 * @author Ng Chi Hao
 * Description: Entity class representing a student library member.
 */

public class Student extends User {

    private String course;
    private int yearOfStudy;

    public Student(String id, String name, String course, int yearOfStudy) {
        super(id, name);
        this.course = course;
        this.yearOfStudy = yearOfStudy;
    }
    @Override
    public String getRole() {
        return "Student";
    }

    @Override
    public String getDisplayInfo() {
        return String.format("Course: %s \n  Year of Study: %d", course, yearOfStudy);
    }

    @Override
    public String toFileString() {
        return getId() + "|" + getName() + "|" + course + "|" + yearOfStudy;
    }

    public String getCourse() {
        return course;
    }

    public void setCourse(String course) {
        this.course = course;
    }
    
    public int getYearOfStudy() {
        return yearOfStudy;
    }

    public void setYearOfStudy(int yearOfStudy) {
        this.yearOfStudy = yearOfStudy;
    }
}