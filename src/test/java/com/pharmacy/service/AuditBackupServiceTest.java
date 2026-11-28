package com.pharmacy.service;

import com.pharmacy.model.InventoryBatch;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying Object Serialization and Deserialization with ObjectOutputStream
 * and ObjectInputStream (Unit 3 & Lab 9 of UCS553).
 */
public class AuditBackupServiceTest {

    @Test
    void testSerializationAndDeserializationCycle(@TempDir Path tempDir) throws IOException, ClassNotFoundException {
        AuditBackupService backupService = new AuditBackupService(tempDir.toFile());

        List<InventoryBatch> testBatches = List.of(
                new InventoryBatch(1L, "Cetirizine 10mg", "B-101", LocalDate.of(2025, 1, 1), LocalDate.of(2027, 1, 1), 100),
                new InventoryBatch(2L, "Azithromycin 500mg", "B-102", LocalDate.of(2025, 3, 1), LocalDate.of(2026, 12, 1), 50)
        );

        // 1. Serialize object graph to binary .ser file using ObjectOutputStream
        File backupFile = backupService.saveBackup("Inventory", testBatches);

        assertNotNull(backupFile);
        assertTrue(backupFile.exists(), "Serialized .ser file must exist on disk");
        assertTrue(backupFile.length() > 0, "Serialized file must have binary content");

        // 2. Deserialize binary file back into memory using ObjectInputStream
        AuditBackupService.BackupSnapshot restored = backupService.readBackup(backupFile);

        assertNotNull(restored);
        assertEquals("Inventory", restored.getBackupType());
        assertNotNull(restored.getTimestamp());
        assertEquals(2, restored.getRecords().size(), "Must restore exactly 2 serialized records");

        // Verify restored contents match original
        Object firstObj = restored.getRecords().get(0);
        assertTrue(firstObj instanceof InventoryBatch);
        InventoryBatch b1 = (InventoryBatch) firstObj;
        assertEquals("Cetirizine 10mg", b1.medicineName());
        assertEquals("B-101", b1.batchNumber());
        assertEquals(100, b1.quantity());
    }
}
