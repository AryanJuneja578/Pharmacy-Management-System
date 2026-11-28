package com.pharmacy.dao;

import com.pharmacy.model.Customer;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.SaleReceipt;
import com.pharmacy.service.CustomerService;
import com.pharmacy.service.DisposalService;
import com.pharmacy.service.InventoryService;
import com.pharmacy.service.MedicineService;
import com.pharmacy.service.SaleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying DaoFactory switching and in-memory offline demo mode (Units 1 & 4).
 */
public class DaoFactoryTest {

    @BeforeEach
    void enableDemoMode() {
        DaoFactory.setDemoMode(true);
    }

    @AfterEach
    void resetMode() {
        DaoFactory.setDemoMode(false);
    }

    @Test
    void testMedicineServiceInDemoMode() throws Exception {
        MedicineService service = new MedicineService();
        List<Medicine> list = service.find("");

        assertFalse(list.isEmpty(), "Demo medicines must be pre-populated");
        assertTrue(list.stream().anyMatch(m -> m.getName().contains("Paracetamol")));

        // Test inserting a new medicine in demo mode
        long newId = service.add("Dolo 650mg", "Micro Labs", "Analgesic", "Tablet", "30");
        assertTrue(newId > 0);
        assertTrue(service.find("Dolo").stream().anyMatch(m -> m.getName().equals("Dolo 650mg")));
    }

    @Test
    void testCustomerServiceInDemoMode() throws Exception {
        CustomerService service = new CustomerService();
        List<Customer> list = service.find("");

        assertFalse(list.isEmpty(), "Demo customers must be pre-populated");
        assertTrue(list.stream().anyMatch(c -> c.getName().contains("Rahul Sharma")));
    }

    @Test
    void testSaleAndInventoryDepletionInDemoMode() throws Exception {
        InventoryService inventoryService = new InventoryService();
        SaleService saleService = new SaleService();

        List<InventoryBatch> initialBatches = inventoryService.findAll();
        assertFalse(initialBatches.isEmpty());

        InventoryBatch paraBatch = initialBatches.stream()
                .filter(b -> b.medicineName().contains("Paracetamol"))
                .findFirst()
                .orElseThrow();
        int initialQty = paraBatch.quantity();

        // Perform demo sale (Medicine ID 1 = Paracetamol, quantity = 5)
        SaleReceipt receipt = saleService.sell(1L, "5");
        assertNotNull(receipt);
        assertEquals(5, receipt.lines().get(0).quantity());

        // Verify inventory batch was decremented in memory
        List<InventoryBatch> updatedBatches = inventoryService.findAll();
        InventoryBatch updatedPara = updatedBatches.stream()
                .filter(b -> b.id() == paraBatch.id())
                .findFirst()
                .orElseThrow();
        assertEquals(initialQty - 5, updatedPara.quantity(), "Batch quantity must decrease by sold amount");
    }

    @Test
    void testDisposalServiceInDemoMode() throws Exception {
        InventoryService inventoryService = new InventoryService();
        DisposalService disposalService = new DisposalService();

        InventoryBatch expiredBatch = inventoryService.findAll().stream()
                .filter(b -> b.batchNumber().equals("CET-EXPIRED"))
                .findFirst()
                .orElseThrow();
        int initialQty = expiredBatch.quantity();

        // Dispose 5 units of the expired batch
        long disposalId = disposalService.recordDisposal(expiredBatch.id(), "5", LocalDate.now(), "Expired stock test");
        assertTrue(disposalId > 0);

        // Verify batch quantity decremented
        InventoryBatch updated = inventoryService.findAll().stream()
                .filter(b -> b.id() == expiredBatch.id())
                .findFirst()
                .orElseThrow();
        assertEquals(initialQty - 5, updated.quantity());
    }
}
