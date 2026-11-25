package com.example.domain;

import java.time.Instant;
import java.util.List;

public record ContactSubmission(
        long id,
        String sessionId,
        String fullName,
        String phone,
        boolean validDrivingLicense,
        Instant createdAt,
        Instant updatedAt,
        List<Long> carBrandIds
) {
}