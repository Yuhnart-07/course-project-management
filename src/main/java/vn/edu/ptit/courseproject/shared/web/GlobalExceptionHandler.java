package vn.edu.ptit.courseproject.shared.web;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import vn.edu.ptit.courseproject.shared.exception.ContractException;

@ControllerAdvice
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final ErrorPages pages;

    public GlobalExceptionHandler(ErrorPages pages) {
        this.pages = pages;
    }

    @ExceptionHandler(Exception.class)
    public void handle(Exception failure, HttpServletResponse response) throws IOException {
        if (failure instanceof ContractException contract) {
            pages.write(response, contract);
            return;
        }
        int status = 500;
        if (failure instanceof AccessDeniedException) {
            status = 403;
        } else if (failure instanceof MaxUploadSizeExceededException) {
            status = 413;
        } else if (failure instanceof MultipartException) {
            status = 400;
        } else if (failure instanceof ErrorResponse error) {
            status = error.getStatusCode().value();
        }
        if (status >= 500) {
            LOG.error("MVC failure type={}", failure.getClass().getSimpleName());
        }
        pages.write(response, status);
    }
}
