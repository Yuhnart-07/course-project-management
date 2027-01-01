package vn.edu.ptit.courseproject.registration.contracts.dto;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record AssessmentProject(Long projectId, String groupName, ProjectStatus status,
                                @Nullable Long assignmentId, boolean everAssigned) {}
