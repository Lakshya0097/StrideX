package com.stridex.controller;

import com.stridex.dto.ActivityResponse;
import com.stridex.dto.PagedResponse;
import com.stridex.service.ActivityService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/activities")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ActivityResponse> uploadGpx(
            Authentication authentication,
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title) {
        ActivityResponse response = activityService.uploadAndAnalyze(authentication.getName(), file, title);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ActivityResponse>> listActivities(
            Authentication authentication,
            @PageableDefault(size = 10, sort = "activityDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(activityService.listActivities(authentication.getName(), pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActivityResponse> getActivity(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(activityService.getActivity(authentication.getName(), id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteActivity(
            Authentication authentication,
            @PathVariable Long id) {
        activityService.deleteActivity(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
