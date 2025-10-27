package com.ExamSeure102.util;

public class Urls {
    public static boolean isAbsolute(String url) {
        if (url == null) return false;
        String u = url.trim().toLowerCase();
        return u.startsWith("http://") || u.startsWith("https://");
    }
    public static String ensureAbsolute(String url, String base) {
        if (url == null || url.isBlank()) return url;
        if (isAbsolute(url)) return url;
        if (base == null || base.isBlank()) return url;
        String b = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        if (url.startsWith("/")) return b + url;
        return b + "/" + url;
    }
}
