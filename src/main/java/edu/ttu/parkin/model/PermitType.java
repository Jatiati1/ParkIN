package edu.ttu.parkin.model;

/** The four permit choices represented in the supplied ParkIN prototype. */
public enum PermitType {
    RESIDENCE("Z", "Residence Hall ePermit", "Parking near campus residence halls."),
    COMMUTER_NORTH("C", "Commuter North ePermit", "Commuter parking on the north side of campus."),
    SATELLITE("CS", "Commuter Satellite", "Satellite commuter parking with a longer walk to campus."),
    PARK_PAY("PA", "Park & Pay", "Short-term parking for campus visits.");

    private final String code;
    private final String displayName;
    private final String description;

    PermitType(String code, String displayName, String description) {
        this.code = code;
        this.displayName = displayName;
        this.description = description;
    }

    public String code() { return code; }
    public String displayName() { return displayName; }
    public String description() { return description; }

    @Override
    public String toString() { return displayName; }
}
