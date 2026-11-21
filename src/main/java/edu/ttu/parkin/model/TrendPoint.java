package edu.ttu.parkin.model;

import java.time.LocalDate;
import java.util.Objects;

/** One daily occupancy value; the starter supplies simulated values only. */
public record TrendPoint(LocalDate date, double occupancyPercent) {
    public TrendPoint {
        Objects.requireNonNull(date, "date");
        if (!Double.isFinite(occupancyPercent) || occupancyPercent < 0 || occupancyPercent > 100) {
            throw new IllegalArgumentException("Occupancy must be between 0 and 100 percent.");
        }
    }
}
