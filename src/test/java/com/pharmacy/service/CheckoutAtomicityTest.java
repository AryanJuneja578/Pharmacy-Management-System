package com.pharmacy.service;

import com.pharmacy.dao.SaleDao;
import com.pharmacy.dao.memory.MemoryInventoryDao;
import com.pharmacy.dao.memory.MemoryMedicineDao;
import com.pharmacy.dao.memory.MemorySaleDao;
import com.pharmacy.exception.InsufficientStockException;
import com.pharmacy.exception.ValidationException;
import com.pharmacy.model.CartItem;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.SellableBatch;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Checkout regression tests: no database connection is opened. */
class CheckoutAtomicityTest {
    @Test void laterShortageRollsBackEarlierRowsAndRetryIsSafe() throws Exception {
        TestSaleDao dao = new TestSaleDao();
        SaleService service = new SaleService(dao);
        List<CartItem> cart = List.of(item(1, 2), item(2, 4));
        assertThrows(InsufficientStockException.class, () -> service.checkout(null, cart));
        assertEquals(Map.of(1L, 5, 2L, 3), dao.quantities);
        assertTrue(dao.sales.isEmpty());
        assertTrue(dao.lines.isEmpty());
        assertEquals(0, dao.commits);
        assertEquals(1, dao.rollbacks);
        assertEquals(2, cart.size());

        var receipts = service.checkout(null, List.of(item(1, 2), item(2, 3)));
        assertEquals(2, receipts.size());
        assertEquals(Map.of(1L, 3, 2L, 0), dao.quantities);
        assertEquals(List.of(200L, 300L), dao.sales);
        assertEquals(2, dao.lines.size());
        assertEquals(1, dao.commits);
        assertEquals(2, dao.begins);
    }

    @Test void laterWriteFailureRollsBackStockAndAllRecords() {
        TestSaleDao dao = new TestSaleDao();
        dao.failSecondLine = true;
        assertThrows(SQLException.class, () -> new SaleService(dao).checkout(null,
                List.of(item(1, 2), item(2, 1))));
        assertEquals(Map.of(1L, 5, 2L, 3), dao.quantities);
        assertTrue(dao.sales.isEmpty());
        assertTrue(dao.lines.isEmpty());
        assertEquals(0, dao.commits);
        assertEquals(1, dao.rollbacks);
    }

    @Test void commitFailureRollsBackTheCart() {
        TestSaleDao dao = new TestSaleDao();
        dao.failCommit = true;
        assertThrows(SQLException.class, () -> new SaleService(dao).checkout(null,
                List.of(item(1, 1), item(2, 1))));
        assertEquals(Map.of(1L, 5, 2L, 3), dao.quantities);
        assertTrue(dao.sales.isEmpty());
        assertTrue(dao.lines.isEmpty());
        assertEquals(1, dao.rollbacks);
    }

    @Test void duplicateMedicineRowsCannotReuseAlreadyAllocatedStock() {
        TestSaleDao dao = new TestSaleDao();
        assertThrows(InsufficientStockException.class, () -> new SaleService(dao).checkout(null,
                List.of(item(1, 3), item(1, 3))));
        assertEquals(5, dao.quantities.get(1L));
        assertTrue(dao.sales.isEmpty());
    }

    @Test void invalidLaterRowIsRejectedBeforeStartingTransaction() {
        TestSaleDao dao = new TestSaleDao();
        assertThrows(ValidationException.class, () -> new SaleService(dao).checkout(null,
                List.of(item(1, 1), item(2, 0))));
        assertEquals(0, dao.begins);
    }

    @Test void checkoutTotalOverflowRollsBackEarlierRows() {
        TestSaleDao dao = new TestSaleDao();
        dao.price = Long.MAX_VALUE;
        var error = assertThrows(ValidationException.class, () -> new SaleService(dao).checkout(null,
                List.of(item(1, 1), item(2, 1))));
        assertEquals("Total amount is too large.", error.getMessage());
        assertEquals(Map.of(1L, 5, 2L, 3), dao.quantities);
        assertTrue(dao.sales.isEmpty());
        assertTrue(dao.lines.isEmpty());
    }

    @Test void singleMedicineSaleStillCommitsOnce() throws Exception {
        TestSaleDao dao = new TestSaleDao();
        var receipt = new SaleService(dao).sell(1, "2");
        assertEquals(200, receipt.totalPaise());
        assertEquals(1, dao.commits);
        assertEquals(1, dao.begins);
    }

    @Test void demoRollbackRestoresBatchChangedByMultipleRows() throws Exception {
        var inventory = MemoryInventoryDao.getInstance();
        List<InventoryBatch> original = inventory.findAll();
        Medicine medicine = MemoryMedicineDao.getInstance().findById(1L).orElseThrow();
        LocalDate today = LocalDate.now();
        InventoryBatch batch = new InventoryBatch(99999, medicine.getName(), "checkout-test",
                today.minusDays(1), today.plusDays(30), 5);
        try {
            inventory.getInternalList().clear();
            inventory.getInternalList().add(batch);
            SaleService service = new SaleService(MemorySaleDao.getInstance());
            assertThrows(InsufficientStockException.class, () -> service.checkout(null,
                    List.of(new CartItem(medicine, 1), new CartItem(medicine, 1), new CartItem(medicine, 4))));
            assertEquals(List.of(batch), inventory.findAll());
            service.checkout(null, List.of(new CartItem(medicine, 1), new CartItem(medicine, 1)));
            assertEquals(3, inventory.findAll().getFirst().quantity());
        } finally {
            inventory.getInternalList().clear();
            inventory.getInternalList().addAll(original);
        }
    }

    private static CartItem item(long id, int quantity) {
        return new CartItem(new Medicine(id, "Medicine " + id, "", "", "strip", 0, true), quantity);
    }

    // A transaction snapshots stock and the ledger so rollback assertions include both.
    private static class TestSaleDao implements SaleDao {
        Map<Long, Integer> quantities = new HashMap<>(Map.of(1L, 5, 2L, 3));
        List<Long> sales = new ArrayList<>();
        List<Long> lines = new ArrayList<>();
        long price = 100;
        int begins, commits, rollbacks;
        boolean failSecondLine, failCommit;

        @Override public SaleTransaction beginTransaction() {
            begins++;
            return new SaleTransaction() {
                final Map<Long, Integer> previousQuantities = new HashMap<>(quantities);
                final List<Long> previousSales = new ArrayList<>(sales);
                final List<Long> previousLines = new ArrayList<>(lines);
                boolean committed;

                @Override public LockedStock lockSellableBatches(long id, LocalDate date) {
                    return new LockedStock("Medicine " + id, List.of(
                            new SellableBatch(id, "Batch " + id, date, quantities.get(id), price)));
                }
                @Override public long insertSale(LocalDate date, long total) {
                    return insertSale(null, date, total);
                }
                @Override public long insertSale(Long customerId, LocalDate date, long total) {
                    sales.add(total);
                    return sales.size();
                }
                @Override public void decreaseBatch(long id, int quantity) {
                    quantities.put(id, quantities.get(id) - quantity);
                }
                @Override public void insertSaleItem(long saleId, long batchId, int quantity, long unitPrice)
                        throws SQLException {
                    if (failSecondLine && !lines.isEmpty()) throw new SQLException("Simulated write failure");
                    lines.add(batchId);
                }
                @Override public void commit() throws SQLException {
                    if (failCommit) throw new SQLException("Simulated commit failure");
                    commits++;
                    committed = true;
                }
                @Override public void close() {
                    if (!committed) {
                        quantities = previousQuantities;
                        sales = previousSales;
                        lines = previousLines;
                        rollbacks++;
                    }
                }
            };
        }
    }
}
