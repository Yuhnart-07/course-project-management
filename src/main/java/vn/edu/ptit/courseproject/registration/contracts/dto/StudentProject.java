package vn.edu.ptit.courseproject.registration.contracts.dto;

import org.jspecify.annotations.NullMarked;

/** UC-047. Only the signed-in student's current group in the selected class. */
@NullMarked
public record StudentProject(Long projectId, String groupName, boolean leader, ProjectStatus status) {}
