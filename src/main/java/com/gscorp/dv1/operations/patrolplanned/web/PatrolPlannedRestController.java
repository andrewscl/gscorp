package com.gscorp.dv1.operations.patrolplanned.web;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import com.gscorp.dv1.operations.patrolexecution.application.PhotoFile;
import com.gscorp.dv1.operations.patrolplanned.application.PatrolPlannedService;
import com.gscorp.dv1.operations.patrolplanned.web.dto.PatrolPlannedDetailDto;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/patrols-planned")
@RequiredArgsConstructor
public class PatrolPlannedRestController {

    private final PatrolPlannedService patrolPlannedService;

    @GetMapping("/{externalId}")
    public PatrolPlannedDetailDto detail(@PathVariable UUID externalId) {
        return patrolPlannedService.getDetail(externalId);
    }

    @GetMapping("/{externalId}/photos/{photoId}")
    public ResponseEntity<Resource> photo(@PathVariable UUID externalId, @PathVariable UUID photoId) {
        PhotoFile f = patrolPlannedService.getPhotoFileForReview(externalId, photoId);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(f.contentType()))
                    .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                    .header("X-Content-Type-Options", "nosniff")
                    .body(new FileSystemResource(f.path()));
}

}
