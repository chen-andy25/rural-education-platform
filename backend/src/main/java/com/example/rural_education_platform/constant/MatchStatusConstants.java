package com.example.rural_education_platform.constant;

import java.util.List;

public final class MatchStatusConstants {

    public static final String PENDING = "pending";
    public static final String PENDING_PARENT = "pending_parent";
    public static final String MATCHED = "matched";
    public static final String REJECTED = "rejected";

    public static final List<String> ACTIVE_STATUSES = List.of(PENDING, PENDING_PARENT, MATCHED);

    private MatchStatusConstants() {
    }
}
