package model;

import exception.InvalidIncidentException;

/** Mammals can be large and aggressive when injured. */
public class Mammal extends Animal {
    public Mammal(String species, Condition condition) throws InvalidIncidentException {
        super(species, condition);
    }

    @Override
    public String getCategory() { return "mammal"; }

    @Override
    public int getRiskFactor() { return 3; }
}
