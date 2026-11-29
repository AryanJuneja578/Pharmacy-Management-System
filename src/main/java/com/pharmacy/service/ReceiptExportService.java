package com.pharmacy.service;

import com.pharmacy.model.SaleLine;
import com.pharmacy.model.SaleReceipt;
import com.pharmacy.util.AppLogger;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.logging.Logger;

/**
 * Service exporting sales invoices to text files using Character Streams (BufferedWriter, FileWriter).
 * Directly demonstrates Java Character Streams as taught in Unit 3 of UCS553.
 */
public class ReceiptExportService {
    private static final Logger logger = AppLogger.getLogger(ReceiptExportService.class);
    private final File receiptsDir;

    public ReceiptExportService() {
        this(new File("receipts"));
    }

    public ReceiptExportService(File receiptsDir) {
        this.receiptsDir = receiptsDir;
        if (!this.receiptsDir.exists()) {
            this.receiptsDir.mkdirs();
        }
    }

    public File exportReceipt(SaleReceipt receipt) throws IOException {
        String fileName = "receipt_" + receipt.saleId() + ".txt";
        File file = new File(receiptsDir, fileName);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("=================================================");
            writer.newLine();
            writer.write("           PHARMACY MANAGEMENT SYSTEM            ");
            writer.newLine();
            writer.write("                TAX INVOICE / BILL               ");
            writer.newLine();
            writer.write("=================================================");
            writer.newLine();
            writer.write("Invoice No : #" + receipt.saleId());
            writer.newLine();
            writer.write("Date       : " + receipt.saleDate().format(DateTimeFormatter.ISO_LOCAL_DATE));
            writer.newLine();
            writer.write("Customer   : " + receipt.customerName());
            writer.newLine();
            writer.write("Medicine   : " + receipt.medicineName());
            writer.newLine();
            writer.write("-------------------------------------------------");
            writer.newLine();
            writer.write(String.format("%-15s %-8s %-12s %-12s", "Batch", "Qty", "Unit Price", "Total"));
            writer.newLine();
            writer.write("-------------------------------------------------");
            writer.newLine();

            for (SaleLine line : receipt.lines()) {
                writer.write(String.format("%-15s %-8d %-12s %-12s",
                        line.batchNumber(),
                        line.quantity(),
                        formatMoney(line.unitPricePaise()),
                        formatMoney(line.totalPaise())));
                writer.newLine();
            }

            writer.write("-------------------------------------------------");
            writer.newLine();
            writer.write(String.format("%-37s %-12s", "GRAND TOTAL:", formatMoney(receipt.totalPaise())));
            writer.newLine();
            writer.write("=================================================");
            writer.newLine();
            writer.write("      Thank you for your purchase! Stay well!     ");
            writer.newLine();
            writer.flush();
        }

        logger.info("Exported receipt for sale #" + receipt.saleId() + " to " + file.getAbsolutePath());
        return file;
    }

    private static String formatMoney(long paise) {
        return "Rs. " + BigDecimal.valueOf(paise, 2).toPlainString();
    }
}
