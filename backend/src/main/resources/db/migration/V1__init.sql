CREATE TABLE athletes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_athletes PRIMARY KEY (id),
    CONSTRAINT uk_athletes_email UNIQUE (email)
);

CREATE TABLE activities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    athlete_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    source_filename VARCHAR(255) NULL,
    activity_date DATETIME(6) NOT NULL,
    track_point_count INT NOT NULL,
    distance_meters DOUBLE NOT NULL,
    duration_seconds BIGINT NOT NULL,
    average_pace_sec_per_km DOUBLE NOT NULL,
    elevation_gain_meters DOUBLE NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_activities PRIMARY KEY (id),
    CONSTRAINT fk_activities_athlete FOREIGN KEY (athlete_id) REFERENCES athletes (id)
);

CREATE INDEX idx_activities_athlete_date ON activities (athlete_id, activity_date);
CREATE INDEX idx_activities_athlete_created ON activities (athlete_id, created_at);

CREATE TABLE predictions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    predicted_5k_seconds BIGINT NOT NULL,
    predicted_10k_seconds BIGINT NOT NULL,
    predicted_half_marathon_seconds BIGINT NOT NULL,
    easy_pace_sec_per_km DOUBLE NOT NULL,
    marathon_pace_sec_per_km DOUBLE NOT NULL,
    threshold_pace_sec_per_km DOUBLE NOT NULL,
    interval_pace_sec_per_km DOUBLE NOT NULL,
    repetition_pace_sec_per_km DOUBLE NOT NULL,
    riegel_exponent DOUBLE NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_predictions PRIMARY KEY (id),
    CONSTRAINT uk_predictions_activity UNIQUE (activity_id),
    CONSTRAINT fk_predictions_activity FOREIGN KEY (activity_id) REFERENCES activities (id)
);
