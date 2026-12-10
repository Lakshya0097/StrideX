package com.stridex.dto;

public record RoutePointDto(
        double latitude,
        double longitude,
        Double elevationMeters,
        double cumulativeDistanceMeters
) {
}
