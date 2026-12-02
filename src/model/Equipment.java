package model;

import java.util.Locale;

// Represents a piece of rescue equipment (ex: "net" or "ladder")
public class Equipment {
    private final String name;

    // Validates and stores the name in lowercase so comparisons ignore case
    public Equipment(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Equipment name is empty");
        this.name = name.trim().toLowerCase(Locale.ROOT);
    }

    public String getName() { return name; }

    // Checks if two Equipment objects have the same name
    @Override
    public boolean equals(Object o) { return o instanceof Equipment e && e.name.equals(name); }

    @Override
    public int hashCode() { return name.hashCode(); }

    @Override
    public String toString() { return name; }
}
