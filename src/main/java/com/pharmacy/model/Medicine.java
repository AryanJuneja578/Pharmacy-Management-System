package com.pharmacy.model;

public record Medicine(long id, String name, String manufacturer, String category, String unit,
                       int reorderLevel, boolean active) { }
