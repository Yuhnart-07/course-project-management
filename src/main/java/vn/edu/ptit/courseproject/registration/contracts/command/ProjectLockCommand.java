package vn.edu.ptit.courseproject.registration.contracts.command;

import org.jspecify.annotations.NullMarked;

/** Khóa trong giao dịch đang chạy, sau khi bên gọi kiểm tra phạm vi. */
@NullMarked
public interface ProjectLockCommand {
    void lockProject(Long projectId);
    void lockClassProjects(Long classId);
}
