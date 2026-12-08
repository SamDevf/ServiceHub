package com.servicehub.api.v1;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;

@RestControllerAdvice(assignableTypes = MarketplaceController.class)
class MarketplaceProblems extends ResponseEntityExceptionHandler {

    static ErrorResponseException problem(HttpStatus status, String type, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setType(URI.create("urn:servicehub:problem:" + type));
        body.setProperty("timestamp", Instant.now());
        return new ErrorResponseException(status, body, null);
    }

    static void write(HttpServletRequest request, HttpServletResponse response, ObjectMapper mapper,
                      HttpStatus status, String type, String detail) throws IOException {
        ProblemDetail body = problem(status, type, detail).getBody();
        body.setInstance(URI.create(request.getRequestURI()));
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), body);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, org.springframework.http.HttpHeaders headers,
            org.springframework.http.HttpStatusCode status, org.springframework.web.context.request.WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            problem.setProperty("timestamp", Instant.now());
            if (URI.create("about:blank").equals(problem.getType())) {
                problem.setType(URI.create("urn:servicehub:problem:http-" + status.value()));
            }
        }
        return super.createResponseEntity(body, headers, status, request);
    }
}
