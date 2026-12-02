package model;

import exception.InvalidIncidentException;

/** Birds are fragile but low risk to handlers. */
public class Bird extends Animal {
    public Bird(String species, Condition condition) throws InvalidIncidentException {
        super(species, condition);
    }

    @Override
    public String getCategory() { return "bird"; }

    @Override
    public int getRiskFactor() { return 1; }
}
