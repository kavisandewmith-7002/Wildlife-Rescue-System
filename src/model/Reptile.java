package model;

import exception.InvalidIncidentException;

/** Reptiles may bite or be venomous. */
public class Reptile extends Animal {
    public Reptile(String species, Condition condition) throws InvalidIncidentException {
        super(species, condition);
    }

    @Override
    public String getCategory() { return "reptile"; }

    @Override
    public int getRiskFactor() { return 2; }
}
