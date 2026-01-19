package model.enums;

public enum ArrivalModel {
    FIXED_INTERVAL,
    POISSON;

    public static ArrivalModel fromString(String raw) {
        if (raw == null || raw.isBlank()) return FIXED_INTERVAL;
        try { return ArrivalModel.valueOf(raw.trim().toUpperCase()); }
        catch (IllegalArgumentException e) { return FIXED_INTERVAL; }
    }
}