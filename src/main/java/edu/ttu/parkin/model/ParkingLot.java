package edu.ttu.parkin.model;

import java.util.Objects;

/** A lot's stable metadata. Map coordinates refer to the illustrative campus map. */
public record ParkingLot(String id, String name, PermitType permit, String landmark,
                         int walkMinutes, int capacity, double mapX, double mapY) {
    public ParkingLot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(permit, "permit");
        Objects.requireNonNull(landmark, "landmark");
        if (id.isBlank() || name.isBlank() || landmark.isBlank()) {
            throw new IllegalArgumentException("Lot text must not be blank.");
        }
        if (walkMinutes < 0 || capacity <= 0) {
            throw new IllegalArgumentException("A lot needs a positive capacity and a nonnegative walk time.");
        }
        if (!Double.isFinite(mapX) || !Double.isFinite(mapY)
                || mapX < 0 || mapX > 1 || mapY < 0 || mapY > 1) {
            throw new IllegalArgumentException("Map coordinates must be between 0 and 1.");
        }
    }
}
