// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.isolscross.save.SaveSlots.Info.Status;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SaveSlotsTest {
    private static String runA;
    private static String runB;

    private final Map<String, String> backing = new HashMap<>();
    private final SaveSlots slots = new SaveSlots(new KeyValueStore() {
        @Override public String get(String key) { return backing.get(key); }
        @Override public void put(String key, String value) { backing.put(key, value); }
        @Override public void remove(String key) { backing.remove(key); }
    });

    @BeforeAll
    static void saves() throws Exception {
        RunSaveTest.load();
        runA = RunSave.toJson(RunSaveTest.played(1));
        runB = RunSave.toJson(RunSaveTest.played(2));
    }

    @Test
    void slotsSaveAndLoadIndependently() {
        slots.store(1).save(runA);
        slots.store(2).save(runB);
        assertEquals(runA, slots.store(1).load());
        assertEquals(runB, slots.store(2).load());
        assertEquals(Status.EMPTY, slots.info(3).status());
        assertEquals(RunSave.snapshotFromJson(runA), slots.info(1).run());
        assertEquals(RunSave.snapshotFromJson(runB), slots.info(2).run());
    }

    @Test
    void deletingOneSlotLeavesTheOthers() {
        for (int i = 1; i <= SaveSlots.COUNT; i++) slots.store(i).save(i == 2 ? runB : runA);
        slots.store(2).delete();
        assertNull(slots.store(2).load());
        assertEquals(Status.EMPTY, slots.info(2).status());
        assertEquals(runA, slots.store(1).load());
        assertEquals(runA, slots.store(3).load());
    }

    @Test
    void legacySingleSaveMovesIntoSlotOneOnce() {
        backing.put("run", runA);
        slots.migrateLegacy();
        assertEquals(runA, slots.store(1).load());
        assertNull(backing.get("run"));
        // A later save in slot 1 isn't replaced by running migration again.
        slots.store(1).save(runB);
        slots.migrateLegacy();
        assertEquals(runB, slots.store(1).load());
    }

    @Test
    void migrationNeverOverwritesAFilledSlotOne() {
        slots.store(1).save(runB);
        backing.put("run", runA);
        slots.migrateLegacy();
        assertEquals(runB, slots.store(1).load());
        assertNull(backing.get("run"));
    }

    @Test
    void unreadableSaveIsReportedNotThrown() {
        slots.store(1).save("{\"version\":1}");
        slots.store(2).save("not json at all");
        assertEquals(Status.UNREADABLE, slots.info(1).status());
        assertEquals(Status.UNREADABLE, slots.info(2).status());
    }

    @Test
    void slotNumbersOutsideTheRangeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> slots.store(0));
        assertThrows(IllegalArgumentException.class, () -> slots.store(SaveSlots.COUNT + 1));
    }
}
