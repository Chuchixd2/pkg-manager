package com.pkgmanager.model;

public class Game {
    public String id;
    public String title;
    public String titleId;
    public String region;
    public String version;
    public long size;
    public String image;
    public String pkgUrl;
    public String description;

    // estado local
    public enum Status { NONE, DOWNLOADING, READY, SENDING, ERROR }
    public Status status = Status.NONE;
    public int progress = 0;
    public String speed = "";
    public String error = "";

    public String formattedSize() {
        if (size > 1_000_000_000L) return String.format("%.1f GB", size / 1e9);
        if (size > 1_000_000L)     return String.format("%.1f MB", size / 1e6);
        return String.format("%d KB", size / 1000);
    }
}
