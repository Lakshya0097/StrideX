package com.stridex.repository;

import com.stridex.entity.Activity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    @EntityGraph(attributePaths = "prediction")
    Page<Activity> findByAthleteId(Long athleteId, Pageable pageable);

    @EntityGraph(attributePaths = "prediction")
    Optional<Activity> findByIdAndAthleteId(Long id, Long athleteId);

    List<Activity> findByAthleteIdOrderByActivityDateDescIdDesc(Long athleteId, Pageable pageable);
}
