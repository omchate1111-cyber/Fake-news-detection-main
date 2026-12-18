package com.healthai.health.exception;
import com.healthai.health.dto.ApiResponse;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
@RestControllerAdvice
public class GlobalExceptionHandler {
 @ExceptionHandler(ResponseStatusException.class) ResponseEntity<ApiResponse> status(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).body(new ApiResponse(false,e.getReason()));}
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ApiResponse> invalid(MethodArgumentNotValidException e){
  var f=e.getBindingResult().getFieldError();return ResponseEntity.badRequest().body(new ApiResponse(false,f==null?"Invalid input":f.getField()+": "+f.getDefaultMessage()));}
 @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,org.springframework.web.bind.MissingServletRequestParameterException.class,org.springframework.web.multipart.support.MissingServletRequestPartException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
 ResponseEntity<ApiResponse> malformed(Exception e){return ResponseEntity.badRequest().body(new ApiResponse(false,"Invalid or missing input"));}
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<ApiResponse> conflict(Exception e){return ResponseEntity.status(409).body(new ApiResponse(false,"Conflicting or invalid database entry"));}
 @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<ApiResponse> size(Exception e){return ResponseEntity.status(413).body(new ApiResponse(false,"File exceeds 5 MB"));}
}
