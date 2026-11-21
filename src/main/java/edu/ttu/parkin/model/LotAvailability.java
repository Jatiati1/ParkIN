package edu.ttu.parkin.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** An immutable availability snapshot, independent of JavaFX controls. */
public record LotAvailability(String lotId, int available, int capacity,
                              Instant updatedAt, List<TrendPoint> trend) {
    public LotAvailability {
        Objects.requireNonNull(lotId, "lotId");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (lotId.isBlank() || capacity <= 0 || available < 0 || available > capacity) {
            throw new IllegalArgumentException("Availability must be between zero and the lot's positive capacity.");
        }
        trend = List.copyOf(Objects.requireNonNull(trend, "trend"));
    }

    public int occupied() { return capacity - available; }
    public double occupancyPercent() { return occupied() * 100.0 / capacity; }
    public double availabilityPercent() { return available * 100.0 / capacity; }
    public boolean isFull() { return available == 0; }
}
