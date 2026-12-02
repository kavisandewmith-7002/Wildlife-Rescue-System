package model;

import exception.InvalidIncidentException;

// Represents a member of the public who reports an incident
public class Reporter extends Person {
    // Passes details up to the Person constructor
    public Reporter(String name, String contactDetails) throws InvalidIncidentException {
        super(name, contactDetails);
    }

    @Override
    public String getRole() { return "Reporter"; }
}
