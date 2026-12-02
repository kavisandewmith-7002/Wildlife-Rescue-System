package model;

import exception.InvalidIncidentException;

//Base class for all animals in the system
public abstract class Animal {
    private final String species;
    private final Condition condition;

    // validates inputs and sets basic animal details
    protected Animal(String species, Condition condition) throws InvalidIncidentException {
        if (species == null || species.isBlank())
            throw new InvalidIncidentException("Species must not be empty");
        if (condition == null)
            throw new InvalidIncidentException("Condition must not be null");
        this.species = species.trim();
        this.condition = condition;
    }

    public String getSpecies() { return species; }
    public Condition getCondition() { return condition; }

    // returns whether bird, reptile or mammal.
    public abstract String getCategory();

    // Extra risk score based on the animal type
    public abstract int getRiskFactor();

    // Creates the right Animal subclass from a category string
    public static Animal create(String category, String species, Condition condition)
            throws InvalidIncidentException {
        if (category == null || category.isBlank())
            throw new InvalidIncidentException("Animal type is missing");
        switch (category.trim().toLowerCase()) {
            case "bird":    return new Bird(species, condition);
            case "reptile": return new Reptile(species, condition);
            case "mammal":  return new Mammal(species, condition);
            default:
                throw new InvalidIncidentException("Invalid animal type '" + category
                        + "' (use bird, reptile or mammal)");
        }
    }

    @Override
    public String toString() { return species + " (" + getCategory() + ", " + condition + ")"; }
}
