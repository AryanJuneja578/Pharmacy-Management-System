package com.pharmacy.service;

import com.pharmacy.dao.DisposalDao;
import com.pharmacy.dao.JdbcDisposalDao;
import com.pharmacy.exception.ValidationException;
import com.pharmacy.model.DisposalRecord;
import com.pharmacy.util.AppLogger;

import java.time.LocalDate;
import java.util.List;
import java.util.logging.Logger;

/**
 * Service managing the write-off and disposal of expired or damaged medicine inventory.
 */
public class DisposalService {
    private static final Logger logger = AppLogger.getLogger(DisposalService.class);
    private final DisposalDao disposals;

    public DisposalService() {
        this(com.pharmacy.dao.DaoFactory.getDisposalDao());
    }

    public DisposalService(DisposalDao disposals) {
        this.disposals = disposals;
    }

    public long recordDisposal(long batchId, String quantityStr, LocalDate disposalDate, String reason) throws Exception {
        if (batchId <= 0) {
            throw new ValidationException("Select an inventory batch to dispose.");
        }
        if (disposalDate == null) {
            throw new ValidationException("Disposal date is required.");
        }
        if (disposalDate.isAfter(LocalDate.now())) {
            throw new ValidationException("Disposal date cannot be in the future.");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new ValidationException("Disposal reason is required (e.g. Expired, Damaged seal).");
        }
        int quantity;
        try {
            quantity = Integer.parseInt(quantityStr.trim());
            if (quantity <= 0) {
                throw new ValidationException("Quantity must be greater than 0.");
            }
        } catch (NumberFormatException e) {
            throw new ValidationException("Quantity must be a valid whole number.");
        }

        logger.info("Executing stock disposal for batch #" + batchId + ", quantity: " + quantity + ", reason: " + reason);
        return disposals.recordDisposal(batchId, quantity, disposalDate, reason.trim());
    }

    public List<DisposalRecord> findAll() throws Exception {
        return disposals.findAll();
    }
}
