package com.edutime.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({ResourceNotFoundException.class, NoResourceFoundException.class})
    public String handleNotFound(Exception ex, HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.NOT_FOUND.value());
        model.addAttribute("statusCode", 404);
        model.addAttribute("errorTitle", "Resource Not Found");
        model.addAttribute("errorMessage", ex instanceof ResourceNotFoundException ? ex.getMessage() : "The requested page was not found.");
        return "error/error";
    }

    @ExceptionHandler({AccessDeniedException.class, UnauthorizedOperationException.class})
    public String handleForbidden(Exception ex, HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Denied");
        model.addAttribute("errorMessage", "You do not have permission to access this resource or perform this action.");
        return "error/error";
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String handleDataIntegrity(DataIntegrityViolationException ex, HttpServletResponse response, Model model) {
        log.warn("Data integrity violation encountered: {}", ex.getMostSpecificCause().getMessage());
        response.setStatus(HttpStatus.CONFLICT.value());
        model.addAttribute("statusCode", 409);
        model.addAttribute("errorTitle", "Data Constraint Conflict");
        model.addAttribute("errorMessage", "The operation could not be completed because of a duplicate or referenced record constraint.");
        return "error/error";
    }

    @ExceptionHandler(Exception.class)
    public String handleGeneric(Exception ex, HttpServletResponse response, Model model) {
        log.error("Unhandled application error", ex);
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        model.addAttribute("statusCode", 500);
        model.addAttribute("errorTitle", "Unexpected Application Error");
        model.addAttribute("errorMessage", "An unexpected error occurred while processing your request. Please try again.");
        return "error/error";
    }
}
