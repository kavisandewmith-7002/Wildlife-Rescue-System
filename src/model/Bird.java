package model;

import exception.InvalidIncidentException;

// Represents a bird (low handling risk)
public class Bird extends Animal {

    // Passes details up to the Animal constructor
    public Bird(String species, Condition condition) throws InvalidIncidentException {
        super(species, condition);
    }

    @Override
    public String getCategory() { return "bird"; }

    // Birds have a low risk factor of 1
    @Override
    public int getRiskFactor() { return 1; }
}
