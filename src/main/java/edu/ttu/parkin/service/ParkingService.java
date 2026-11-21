package edu.ttu.parkin.service;

import edu.ttu.parkin.model.LotAvailability;
import edu.ttu.parkin.model.ParkingLot;
import edu.ttu.parkin.model.PermitType;

import java.util.List;
import java.util.Locale;

/** Replace this boundary with a data provider when a real parking API exists. */
public interface ParkingService {
    List<ParkingLot> lots();

    LotAvailability availability(String lotId);

    void refresh();

    /** A null permit shows every lot; search matches lot ID, name, and nearby landmark. */
    default List<ParkingLot> findLots(PermitType permit, String query) {
        String term = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        return lots().stream()
                .filter(lot -> permit == null || lot.permit() == permit)
                .filter(lot -> term.isEmpty() || (lot.id() + " " + lot.name() + " " + lot.landmark())
                        .toLowerCase(Locale.ROOT).contains(term))
                .toList();
    }
}
