package com.stridex.util;

/**
 * Helpers for running pace and duration calculations and formatting.
 */
public final class PaceUtils {

    private PaceUtils() {
    }

    public static double computeAveragePaceSecondsPerKm(double distanceMeters, long durationSeconds) {
        if (distanceMeters <= 0) {
            throw new IllegalArgumentException("Distance must be greater than 0 meters");
        }
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("Duration must be greater than 0 seconds");
        }
        double distanceKm = distanceMeters / 1000.0;
        return durationSeconds / distanceKm;
    }

    public static String formatPacePerKm(double secondsPerKm) {
        if (secondsPerKm <= 0 || Double.isNaN(secondsPerKm) || Double.isInfinite(secondsPerKm)) {
            return "0:00 /km";
        }
        long roundedSeconds = Math.round(secondsPerKm);
        long minutes = roundedSeconds / 60;
        long seconds = roundedSeconds % 60;
        return String.format("%d:%02d /km", minutes, seconds);
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds < 0) {
            throw new IllegalArgumentException("Duration cannot be negative");
        }
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }
}
