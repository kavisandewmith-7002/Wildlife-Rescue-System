package model;

import exception.InvalidIncidentException;

/** Abstract parent of all people in the system (abstraction + inheritance). */
public abstract class Person {
    private final String name;            // private = encapsulation
    private final String contactDetails;

    protected Person(String name, String contactDetails) throws InvalidIncidentException {
        if (name == null || name.isBlank())
            throw new InvalidIncidentException("Name must not be empty");
        if (contactDetails == null || contactDetails.isBlank())
            throw new InvalidIncidentException("Contact details must not be empty");
        this.name = name.trim();
        this.contactDetails = contactDetails.trim();
    }

    public String getName() { return name; }
    public String getContactDetails() { return contactDetails; }

    /** Each subclass says what role it plays (polymorphism). */
    public abstract String getRole();

    @Override
    public String toString() { return getRole() + ": " + name + " (" + contactDetails + ")"; }
}
