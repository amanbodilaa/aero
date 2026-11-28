package com.aero.util;

public class SqlText {
    public static String escapeLike(String term) {
        if (term == null) return "";
        return term.replace("\\", "\\\\")
                   .replace("%", "\\%")
                   .replace("_", "\\_");
    }
}
