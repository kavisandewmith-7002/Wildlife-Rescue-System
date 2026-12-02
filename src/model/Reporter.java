package model;

import exception.InvalidIncidentException;

/** A member of the public who reports an incident. */
public class Reporter extends Person {
    public Reporter(String name, String contactDetails) throws InvalidIncidentException {
        super(name, contactDetails);
    }

    @Override
    public String getRole() { return "Reporter"; }
}
