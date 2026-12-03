package com.stridex.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "predictions")
public class Prediction extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false, unique = true)
    private Activity activity;

    @Column(name = "predicted_5k_seconds", nullable = false)
    private long predicted5kSeconds;

    @Column(name = "predicted_10k_seconds", nullable = false)
    private long predicted10kSeconds;

    @Column(name = "predicted_half_marathon_seconds", nullable = false)
    private long predictedHalfMarathonSeconds;

    @Column(name = "easy_pace_sec_per_km", nullable = false)
    private double easyPaceSecPerKm;

    @Column(name = "marathon_pace_sec_per_km", nullable = false)
    private double marathonPaceSecPerKm;

    @Column(name = "threshold_pace_sec_per_km", nullable = false)
    private double thresholdPaceSecPerKm;

    @Column(name = "interval_pace_sec_per_km", nullable = false)
    private double intervalPaceSecPerKm;

    @Column(name = "repetition_pace_sec_per_km", nullable = false)
    private double repetitionPaceSecPerKm;

    @Column(name = "riegel_exponent", nullable = false)
    private double riegelExponent;

    public Prediction() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Activity getActivity() {
        return activity;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
    }

    public long getPredicted5kSeconds() {
        return predicted5kSeconds;
    }

    public void setPredicted5kSeconds(long predicted5kSeconds) {
        this.predicted5kSeconds = predicted5kSeconds;
    }

    public long getPredicted10kSeconds() {
        return predicted10kSeconds;
    }

    public void setPredicted10kSeconds(long predicted10kSeconds) {
        this.predicted10kSeconds = predicted10kSeconds;
    }

    public long getPredictedHalfMarathonSeconds() {
        return predictedHalfMarathonSeconds;
    }

    public void setPredictedHalfMarathonSeconds(long predictedHalfMarathonSeconds) {
        this.predictedHalfMarathonSeconds = predictedHalfMarathonSeconds;
    }

    public double getEasyPaceSecPerKm() {
        return easyPaceSecPerKm;
    }

    public void setEasyPaceSecPerKm(double easyPaceSecPerKm) {
        this.easyPaceSecPerKm = easyPaceSecPerKm;
    }

    public double getMarathonPaceSecPerKm() {
        return marathonPaceSecPerKm;
    }

    public void setMarathonPaceSecPerKm(double marathonPaceSecPerKm) {
        this.marathonPaceSecPerKm = marathonPaceSecPerKm;
    }

    public double getThresholdPaceSecPerKm() {
        return thresholdPaceSecPerKm;
    }

    public void setThresholdPaceSecPerKm(double thresholdPaceSecPerKm) {
        this.thresholdPaceSecPerKm = thresholdPaceSecPerKm;
    }

    public double getIntervalPaceSecPerKm() {
        return intervalPaceSecPerKm;
    }

    public void setIntervalPaceSecPerKm(double intervalPaceSecPerKm) {
        this.intervalPaceSecPerKm = intervalPaceSecPerKm;
    }

    public double getRepetitionPaceSecPerKm() {
        return repetitionPaceSecPerKm;
    }

    public void setRepetitionPaceSecPerKm(double repetitionPaceSecPerKm) {
        this.repetitionPaceSecPerKm = repetitionPaceSecPerKm;
    }

    public double getRiegelExponent() {
        return riegelExponent;
    }

    public void setRiegelExponent(double riegelExponent) {
        this.riegelExponent = riegelExponent;
    }
}
