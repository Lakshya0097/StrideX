package com.stridex.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(
        name = "activities",
        indexes = {
                @Index(name = "idx_activities_athlete_date", columnList = "athlete_id, activity_date"),
                @Index(name = "idx_activities_athlete_created", columnList = "athlete_id, created_at")
        }
)
public class Activity extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "athlete_id", nullable = false)
    private Athlete athlete;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "source_filename", length = 255)
    private String sourceFilename;

    @Column(name = "activity_date", nullable = false)
    private Instant activityDate;

    @Column(name = "track_point_count", nullable = false)
    private int trackPointCount;

    @Column(name = "distance_meters", nullable = false)
    private double distanceMeters;

    @Column(name = "duration_seconds", nullable = false)
    private long durationSeconds;

    @Column(name = "average_pace_sec_per_km", nullable = false)
    private double averagePaceSecondsPerKm;

    @Column(name = "elevation_gain_meters", nullable = false)
    private double elevationGainMeters;

    @Column(name = "route_points_json", columnDefinition = "LONGTEXT")
    private String routePointsJson;

    @OneToOne(mappedBy = "activity", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Prediction prediction;

    public Activity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Athlete getAthlete() {
        return athlete;
    }

    public void setAthlete(Athlete athlete) {
        this.athlete = athlete;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSourceFilename() {
        return sourceFilename;
    }

    public void setSourceFilename(String sourceFilename) {
        this.sourceFilename = sourceFilename;
    }

    public Instant getActivityDate() {
        return activityDate;
    }

    public void setActivityDate(Instant activityDate) {
        this.activityDate = activityDate;
    }

    public int getTrackPointCount() {
        return trackPointCount;
    }

    public void setTrackPointCount(int trackPointCount) {
        this.trackPointCount = trackPointCount;
    }

    public double getDistanceMeters() {
        return distanceMeters;
    }

    public void setDistanceMeters(double distanceMeters) {
        this.distanceMeters = distanceMeters;
    }

    public long getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(long durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public double getAveragePaceSecondsPerKm() {
        return averagePaceSecondsPerKm;
    }

    public void setAveragePaceSecondsPerKm(double averagePaceSecondsPerKm) {
        this.averagePaceSecondsPerKm = averagePaceSecondsPerKm;
    }

    public double getElevationGainMeters() {
        return elevationGainMeters;
    }

    public void setElevationGainMeters(double elevationGainMeters) {
        this.elevationGainMeters = elevationGainMeters;
    }

    public String getRoutePointsJson() {
        return routePointsJson;
    }

    public void setRoutePointsJson(String routePointsJson) {
        this.routePointsJson = routePointsJson;
    }

    public Prediction getPrediction() {
        return prediction;
    }

    public void attachPrediction(Prediction prediction) {
        this.prediction = prediction;
        if (prediction != null) {
            prediction.setActivity(this);
        }
    }
}
