package vn.edu.ptit.courseproject.registration.contracts.dto;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record AssignmentOption(Long assignmentId, Long projectId, String groupName, ProjectStatus status) {}
