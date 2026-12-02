package model;

import exception.InvalidIncidentException;

// Base class for all people in the system
public abstract class Person {
    private final String name;            // private = encapsulation
    private final String contactDetails;

    // Validates and stores basic person details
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

    // Returns the person's role in the system
    public abstract String getRole();

    @Override
    public String toString() { return getRole() + ": " + name + " (" + contactDetails + ")"; }
}
