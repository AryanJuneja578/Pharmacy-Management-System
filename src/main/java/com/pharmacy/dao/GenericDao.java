package com.pharmacy.dao;

import java.util.List;
import java.util.Optional;

/**
 * Generic DAO interface demonstrating generics, type safety, and standard CRUD operations
 * as taught in Units 2 & 4 of UCS553.
 */
public interface GenericDao<T, ID> {
    Optional<T> findById(ID id) throws Exception;
    List<T> findAll() throws Exception;
}
