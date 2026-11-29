package com.pharmacy.service;

import com.pharmacy.model.SaleLine;
import com.pharmacy.model.SaleReceipt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying Character Stream file operations with BufferedWriter and FileReader
 * (Unit 3 of UCS553).
 */
public class ReceiptExportServiceTest {

    @Test
    void testExportReceiptGeneratesFormattedTextFile(@TempDir Path tempDir) throws IOException {
        ReceiptExportService exportService = new ReceiptExportService(tempDir.toFile());

        List<SaleLine> lines = List.of(
                new SaleLine("BATCH-2026-A", 2, 4500L, 9000L),
                new SaleLine("BATCH-2026-B", 1, 4500L, 4500L)
        );
        SaleReceipt receipt = new SaleReceipt(501L, 10L, "Simran Kaur", "Amoxicillin 500mg",
                LocalDate.of(2026, 11, 29), lines, 13500L);

        // Export receipt using Character Stream (BufferedWriter)
        File exportedFile = exportService.exportReceipt(receipt);

        assertNotNull(exportedFile);
        assertTrue(exportedFile.exists(), "The receipt text file must be created on disk");
        assertTrue(exportedFile.length() > 0, "Receipt file must not be empty");

        // Read and verify the file content using FileReader and BufferedReader (Character Streams)
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(exportedFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }

        String text = content.toString();
        assertTrue(text.contains("Invoice No : #501"));
        assertTrue(text.contains("Customer   : Simran Kaur"));
        assertTrue(text.contains("Medicine   : Amoxicillin 500mg"));
        assertTrue(text.contains("BATCH-2026-A"));
        assertTrue(text.contains("BATCH-2026-B"));
        assertTrue(text.contains("GRAND TOTAL:"));
        assertTrue(text.contains("135.00")); // 13500 paise formatted as Rs. 135.00
    }
}
