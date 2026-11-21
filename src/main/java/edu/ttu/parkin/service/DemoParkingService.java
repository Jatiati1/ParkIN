package edu.ttu.parkin.service;

import edu.ttu.parkin.model.LotAvailability;
import edu.ttu.parkin.model.ParkingLot;
import edu.ttu.parkin.model.PermitType;
import edu.ttu.parkin.model.TrendPoint;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Offline demonstration data. Capacities, walk times, positions, and trends are
 * illustrative; they are not live TTU parking information or navigation advice.
 * Refresh advances a repeatable simulation. C4 stays full for the alternative-lot flow.
 */
public final class DemoParkingService implements ParkingService {
    private static final List<ParkingLot> LOTS = List.of(
            new ParkingLot("C1", "Commuter Lot C1", PermitType.COMMUTER_NORTH,
                    "Jones AT&T Stadium", 4, 180, .69, .32),
            new ParkingLot("C3", "Commuter Lot C3", PermitType.COMMUTER_NORTH,
                    "United Supermarkets Arena", 3, 180, .45, .40),
            new ParkingLot("C4", "Commuter Lot C4", PermitType.COMMUTER_NORTH,
                    "Flint Avenue", 6, 180, .24, .48),
            new ParkingLot("Z1", "Residence Lot Z1", PermitType.RESIDENCE,
                    "Murray Residence Hall", 2, 120, .35, .78),
            new ParkingLot("Z2", "Residence Lot Z2", PermitType.RESIDENCE,
                    "Talkington Hall", 5, 96, .55, .83),
            new ParkingLot("CS", "Commuter Satellite Lot", PermitType.SATELLITE,
                    "Satellite shuttle stop", 12, 420, .14, .66),
            new ParkingLot("PA", "Park & Pay Lot", PermitType.PARK_PAY,
                    "Dan Law Field", 3, 64, .76, .62));

    private static final Map<String, Integer> INITIAL_AVAILABLE = Map.of(
            "C1", 112, "C3", 143, "C4", 0, "Z1", 32, "Z2", 14, "CS", 172, "PA", 9);
    private final Clock clock;
    private final Map<String, LotAvailability> snapshots = new LinkedHashMap<>();
    private int refreshCount;

    public DemoParkingService() {
        this(Clock.system(ZoneId.of("America/Chicago")));
    }

    public DemoParkingService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
        rebuildSnapshots();
    }

    @Override
    public List<ParkingLot> lots() { return LOTS; }

    @Override
    public LotAvailability availability(String lotId) {
        LotAvailability result = snapshots.get(lotId);
        if (result == null) {
            throw new IllegalArgumentException("Unknown parking lot: " + lotId);
        }
        return result;
    }

    @Override
    public void refresh() {
        refreshCount++;
        rebuildSnapshots();
    }

    private void rebuildSnapshots() {
        Instant updatedAt = clock.instant();
        LocalDate today = LocalDate.now(clock);
        for (int index = 0; index < LOTS.size(); index++) {
            ParkingLot lot = LOTS.get(index);
            int change = refreshCount == 0 ? 0 : Math.floorMod(refreshCount * 3 + index * 2, 11) - 5;
            int available = lot.id().equals("C4") ? 0
                    : Math.clamp(INITIAL_AVAILABLE.get(lot.id()) + change, 0, lot.capacity());
            double occupancy = (lot.capacity() - available) * 100.0 / lot.capacity();
            List<TrendPoint> trend = new ArrayList<>();
            for (int day = 29; day >= 0; day--) {
                double historical = lot.id().equals("C4") ? (day > 25 ? 92 + (29 - day) * 2 : 100)
                        : Math.clamp(occupancy + Math.sin((29 - day + index) * .55) * 8 - day * .12, 0, 100);
                trend.add(new TrendPoint(today.minusDays(day), day == 0 ? occupancy : historical));
            }
            snapshots.put(lot.id(), new LotAvailability(lot.id(), available, lot.capacity(), updatedAt, trend));
        }
    }
}
