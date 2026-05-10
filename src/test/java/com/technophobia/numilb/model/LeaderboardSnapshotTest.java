package com.technophobia.numilb.model;

import com.technophobia.numilb.Config;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class LeaderboardSnapshotTest {
    @Test
    void tieBreakersAreDeterministic() {
        LeaderboardEntry a = new LeaderboardEntry(UUID.fromString("00000000-0000-0000-0000-000000000001"), "a", 100, 50, 50, 0);
        LeaderboardEntry b = new LeaderboardEntry(UUID.fromString("00000000-0000-0000-0000-000000000002"), "b", 100, 50, 50, 0);
        LeaderboardEntry c = new LeaderboardEntry(UUID.fromString("00000000-0000-0000-0000-000000000000"), "c", 110, 40, 70, 0);
        LeaderboardSnapshot snapshot = new LeaderboardSnapshot(List.of(a, b, c), 0, "1", false);
        List<LeaderboardEntry> page = snapshot.page(Config.Metric.TOTAL, 1, 10);
        Assertions.assertEquals(c.playerId(), page.get(0).playerId());
        Assertions.assertEquals(a.playerId(), page.get(1).playerId());
        Assertions.assertEquals(b.playerId(), page.get(2).playerId());
    }

    @Test
    void paginationBoundsAreSafe() {
        LeaderboardSnapshot snapshot = new LeaderboardSnapshot(
                List.of(new LeaderboardEntry(UUID.randomUUID(), "a", 1, 1, 0, 0)),
                0,
                "1",
                false);
        Assertions.assertTrue(snapshot.page(Config.Metric.TOTAL, 2, 10).isEmpty());
    }
}
