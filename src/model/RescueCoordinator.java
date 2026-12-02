package model;

import exception.InvalidIncidentException;

/** A coordinator who manages incidents and assigns rescue teams. */
public class RescueCoordinator extends Person {
    private final String coordinatorId;

    public RescueCoordinator(String name, String contactDetails, String coordinatorId)
            throws InvalidIncidentException {
        super(name, contactDetails);
        if (coordinatorId == null || coordinatorId.isBlank())
            throw new InvalidIncidentException("Coordinator ID must not be empty");
        this.coordinatorId = coordinatorId.trim();
    }

    public String getCoordinatorId() { return coordinatorId; }

    @Override
    public String getRole() { return "Rescue Coordinator"; }
}
