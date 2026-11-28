package com.pharmacy.model;

/**
 * Medicine domain entity representing pharmaceutical products.
 * Extends BaseEntity with full encapsulation and validation.
 */
public class Medicine extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private String name;
    private String manufacturer;
    private String category;
    private String unit;
    private int reorderLevel;

    public Medicine() {
        super();
    }

    public Medicine(long id, String name, String manufacturer, String category, String unit,
                    int reorderLevel, boolean active) {
        super(id, active);
        this.name = name == null ? "" : name.trim();
        this.manufacturer = manufacturer == null ? "" : manufacturer.trim();
        this.category = category == null ? "" : category.trim();
        this.unit = unit == null ? "" : unit.trim();
        this.reorderLevel = Math.max(0, reorderLevel);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name.trim(); }

    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer == null ? "" : manufacturer.trim(); }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category == null ? "" : category.trim(); }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit == null ? "" : unit.trim(); }

    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = Math.max(0, reorderLevel); }

    // Compatibility accessors
    public String name() { return getName(); }
    public String manufacturer() { return getManufacturer(); }
    public String category() { return getCategory(); }
    public String unit() { return getUnit(); }
    public int reorderLevel() { return getReorderLevel(); }

    @Override
    public String getDisplaySummary() {
        return getName() + " [" + getCategory() + "] by " + getManufacturer();
    }

    @Override
    public String toString() {
        return getName();
    }
}
