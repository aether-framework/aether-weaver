package com.example.testing;

import java.util.ArrayList;
import java.util.List;

public final class AuditTrail {

    private static final List<String> ENTRIES = new ArrayList<>();

    private AuditTrail() {
    }

    public static synchronized void record(String entry) {
        ENTRIES.add(entry);
    }

    public static synchronized List<String> entries() {
        return List.copyOf(ENTRIES);
    }

    public static synchronized void clear() {
        ENTRIES.clear();
    }
}
