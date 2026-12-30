package vn.edu.ptit.courseproject.assessment.feedback.presentation.form;

/**
 * Biểu mẫu BM10 chỉ nhận các trường được phép gửi khi ghi phản hồi phiên bản bài nộp.
 * Dùng kiểu String cho assignmentId để máy chủ kiểm tra quyền trước khi chuyển kiểu.
 */
public class FeedbackForm {
    private String assignmentId;
    private String requestKey;
    private String content;

    public String getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(String assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getRequestKey() {
        return requestKey;
    }

    public void setRequestKey(String requestKey) {
        this.requestKey = requestKey;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
