package com.example.soil_manager.model.iam.enums;

public enum UserTypes {
    FREE(2, 4),
    INDIVIDUAL(5, 15),
    SMALL(10, 50),
    ENTERPRISE(100, 500);

    private final int gardenLimit;
    private final int deviceLimit;

    UserTypes(int gardenLimit, int deviceLimit) {
        this.gardenLimit = gardenLimit;
        this.deviceLimit = deviceLimit;
    }

    public int getGardenLimit() {
        return gardenLimit;
    }

    public int getDeviceLimit() {
        return deviceLimit;
    }
}
