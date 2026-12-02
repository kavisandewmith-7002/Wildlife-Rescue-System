package model;

import exception.InvalidIncidentException;

// Represents a reptile (moderate handling risk)
public class Reptile extends Animal {
    // Passes details up to the Animal constructor
    public Reptile(String species, Condition condition) throws InvalidIncidentException {
        super(species, condition);
    }

    @Override
    public String getCategory() { return "reptile"; }

    // Reptiles have a medium risk factor of 2
    @Override
    public int getRiskFactor() { return 2; }
}
