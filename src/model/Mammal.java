package model;

import exception.InvalidIncidentException;

// Represents a mammal (higher handling risk)
public class Mammal extends Animal {
    // Passes details up to the Animal constructor
    public Mammal(String species, Condition condition) throws InvalidIncidentException {
        super(species, condition);
    }

    @Override
    public String getCategory() { return "mammal"; }

    @Override
    public int getRiskFactor() { return 3; }
}
