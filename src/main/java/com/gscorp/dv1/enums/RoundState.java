package com.gscorp.dv1.enums;

public enum RoundState {
    SCHEDULED ("programada"),
    IN_WINDOW ("por iniciar"),
    IN_PROGRESS ("en progreso"),
    COMPLETED ("completada"),
    MISSED ("no realizada"),
    CANCELLED ("cancelada");

    private final String displayName;

    RoundState(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
