package com.pharmacy.dao;

import com.pharmacy.model.DashboardData;
import java.time.LocalDate;

/**
 * Data Access Object interface for loading summary dashboard statistics.
 */
public interface DashboardDao {
    DashboardData load(LocalDate today) throws Exception;
}
