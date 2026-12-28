package com.example.reference.points;

import java.util.ArrayList;
import java.util.List;

public final class PointTrace {

    private static final List<String> LINES = new ArrayList<>();

    private PointTrace() {
    }

    public static synchronized void add(String line) {
        LINES.add(line);
    }

    public static synchronized List<String> drain() {
        List<String> lines = List.copyOf(LINES);
        LINES.clear();
        return lines;
    }
}
