package com.pharmacy.dao;

import com.pharmacy.model.PurchaseRequest;

/**
 * Data Access Object interface for recording medicine purchases and batch creation.
 */
public interface PurchaseDao {
    long create(PurchaseRequest purchase) throws Exception;
}
