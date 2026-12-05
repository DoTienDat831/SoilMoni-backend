package com.example.soil_manager.model.dataquality.dto;

import com.example.soil_manager.model.dataquality.enums.IssueStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveDataIssueRequest(
        @NotNull IssueStatus status,
        @Size(max = 500) String resolutionNote
) {}
