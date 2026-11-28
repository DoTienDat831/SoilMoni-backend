package com.example.soil_manager.model.iam.enums;

public enum UserTypes {
    FREE(2),
    INDIVIDUAL(5),
    SMALL(10),
    ENTERPRISE(100);

    private final int gardenLimit;

    UserTypes(int gardenLimit) {
        this.gardenLimit = gardenLimit;
    }

    public int getGardenLimit() {
        return gardenLimit;
    }
}
