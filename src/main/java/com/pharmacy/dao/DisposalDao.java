package com.pharmacy.dao;

import com.pharmacy.model.DisposalRecord;
import java.time.LocalDate;
import java.util.List;

/**
 * Data Access Object interface for recording and auditing expired/damaged stock write-offs.
 */
public interface DisposalDao {
    long recordDisposal(long batchId, int quantity, LocalDate disposalDate, String reason) throws Exception;
    List<DisposalRecord> findAll() throws Exception;
}
