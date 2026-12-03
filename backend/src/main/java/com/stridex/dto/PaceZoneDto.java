package com.stridex.dto;

public record PaceZoneDto(
        String zone,
        String name,
        String description,
        double paceSecondsPerKm,
        String paceFormatted
) {
}
