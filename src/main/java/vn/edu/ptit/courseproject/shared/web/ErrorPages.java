package vn.edu.ptit.courseproject.shared.web;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import vn.edu.ptit.courseproject.shared.exception.ContractException;

public final class ErrorPages {
    private final SpringTemplateEngine engine;

    public ErrorPages(SpringTemplateEngine engine) {
        this.engine = engine;
    }

    public void write(HttpServletResponse response, ContractException error) throws IOException {
        int status = switch (error.code()) {
            case VALIDATION_FAILED -> 400;
            case ACCESS_DENIED -> 403;
            case RESOURCE_NOT_FOUND -> 404;
            case FILE_STORAGE_FAILED -> 500;
            default -> 409;
        };
        render(response, status, ContractError.from(error).message());
    }

    public void write(HttpServletResponse response, int status) throws IOException {
        String message = switch (status) {
            case 403 -> "Bạn không có quyền thực hiện thao tác này.";
            case 404 -> "Không tìm thấy dữ liệu.";
            case 409 -> "Dữ liệu đã thay đổi. Hãy tải lại trang.";
            case 413 -> "Dung lượng tệp hoặc yêu cầu vượt giới hạn cho phép.";
            default -> status >= 500 ? "Hệ thống chưa thể xử lý yêu cầu. Vui lòng thử lại sau."
                    : "Vui lòng kiểm tra lại yêu cầu.";
        };
        render(response, status, message);
    }

    private void render(HttpServletResponse response, int status, String message) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        int page = switch (status) {
            case 403, 404, 409 -> status;
            default -> status >= 500 ? 500 : 400;
        };
        // No inherited request model, flash, exception or URL in this context.
        var context = new Context(Locale.forLanguageTag("vi"), Map.of("status", status, "message", message));
        String html = engine.process("error/" + page, context);
        response.resetBuffer();
        response.setStatus(status);
        response.setHeader("Cache-Control", "no-store");
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write(html);
    }
}
