package model;

import java.util.Locale;

/** A piece of rescue equipment, e.g. "net" or "ladder". Compared ignoring case. */
public class Equipment {
    private final String name;

    public Equipment(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Equipment name is empty");
        this.name = name.trim().toLowerCase(Locale.ROOT);
    }

    public String getName() { return name; }

    @Override
    public boolean equals(Object o) { return o instanceof Equipment e && e.name.equals(name); }

    @Override
    public int hashCode() { return name.hashCode(); }

    @Override
    public String toString() { return name; }
}
