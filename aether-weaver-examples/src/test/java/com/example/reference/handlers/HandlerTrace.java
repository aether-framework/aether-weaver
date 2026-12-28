package com.example.reference.handlers;

import java.util.ArrayList;
import java.util.List;

public final class HandlerTrace {

    private static final List<String> LINES = new ArrayList<>();

    private HandlerTrace() {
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
