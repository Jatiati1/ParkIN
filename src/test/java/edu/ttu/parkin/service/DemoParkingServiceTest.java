package edu.ttu.parkin.service;

import edu.ttu.parkin.model.LotAvailability;
import edu.ttu.parkin.model.ParkingLot;
import edu.ttu.parkin.model.PermitType;
import edu.ttu.parkin.model.TrendPoint;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DemoParkingServiceTest {
    @Test
    void filteringCombinesPermitEligibilityAndCaseInsensitiveSearch() {
        ParkingService service = new DemoParkingService();
        assertEquals(List.of("C1", "C3", "C4"), service.findLots(PermitType.COMMUTER_NORTH, "")
                .stream().map(ParkingLot::id).toList());
        assertEquals(List.of("C1"), service.findLots(null, "  STADIUM  ")
                .stream().map(ParkingLot::id).toList());
        assertTrue(service.findLots(PermitType.RESIDENCE, "stadium").isEmpty());
        assertEquals(7, service.findLots(null, null).size());
        assertTrue(service.findLots(null, "does not exist").isEmpty());
    }

    @Test
    void refreshKeepsCountsValidFullLotFullAndThirtyDayHistoryCurrent() {
        MutableClock clock = new MutableClock(Instant.parse("2026-11-17T18:00:00Z"));
        DemoParkingService service = new DemoParkingService(clock);
        assertEquals(112, service.availability("C1").available());
        assertEquals(180, service.availability("C1").capacity());
        assertEquals(143, service.availability("C3").available());
        assertEquals(180, service.availability("C3").capacity());
        LotAvailability before = service.availability("C1");
        for (int refresh = 0; refresh < 20; refresh++) {
            clock.advance(Duration.ofHours(4));
            service.refresh();
            for (ParkingLot lot : service.lots()) {
                LotAvailability snapshot = service.availability(lot.id());
                assertEquals(lot.capacity(), snapshot.available() + snapshot.occupied());
                assertTrue(snapshot.available() >= 0 && snapshot.available() <= lot.capacity());
                assertEquals(100, snapshot.occupancyPercent() + snapshot.availabilityPercent(), .0001);
                assertEquals(clock.instant(), snapshot.updatedAt());
                assertEquals(30, snapshot.trend().size());
                TrendPoint last = snapshot.trend().getLast();
                assertEquals(java.time.LocalDate.now(clock), last.date());
                assertEquals(snapshot.occupancyPercent(), last.occupancyPercent());
                assertEquals(last.date().minusDays(29), snapshot.trend().getFirst().date());
                assertTrue(snapshot.trend().stream().allMatch(p -> p.occupancyPercent() >= 0
                        && p.occupancyPercent() <= 100));
            }
            assertTrue(service.availability("C4").isFull());
            assertEquals(180, service.availability("C4").occupied());
        }
        assertTrue(service.availability("C1").updatedAt().isAfter(before.updatedAt()));
        assertThrows(IllegalArgumentException.class, () -> service.availability("missing"));
    }

    @Test
    void snapshotsCannotBeMutatedAndInvalidCountsAreRejected() {
        LotAvailability snapshot = new DemoParkingService().availability("C1");
        assertThrows(UnsupportedOperationException.class, () -> snapshot.trend().clear());
        assertThrows(IllegalArgumentException.class,
                () -> new LotAvailability("C1", 11, 10, Instant.now(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new LotAvailability("C1", -1, 10, Instant.now(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new TrendPoint(java.time.LocalDate.now(), Double.NaN));
    }

    private static final class MutableClock extends Clock {
        private Instant current;
        MutableClock(Instant initial) { current = initial; }
        void advance(Duration duration) { current = current.plus(duration); }
        @Override public ZoneId getZone() { return ZoneId.of("America/Chicago"); }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(current, zone); }
        @Override public Instant instant() { return current; }
    }
}
