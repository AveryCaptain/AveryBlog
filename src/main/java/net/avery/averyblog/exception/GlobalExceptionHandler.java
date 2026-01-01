package net.avery.averyblog.exception;
import net.avery.averyblog.common.Result;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException ex) {
        return Result.fail(ex.getCode(), ex.getMessage());
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidationException(MethodArgumentNotValidException ex) {
        String errorMessage = ex.getBindingResult().getFieldError().getDefaultMessage();
        return Result.fail(400, errorMessage);
    }
    @ExceptionHandler(BindException.class)
    public Result<?> handleBindException(BindException ex) {
        String errorMessage = ex.getBindingResult().getFieldError().getDefaultMessage();
        return Result.fail(400, errorMessage);
    }
    @ExceptionHandler(NullPointerException.class)
    public Result<Void> handleNullPointerException(NullPointerException ex) {
        String errorMessage = ex.getMessage();
        return Result.fail(500, "系统内部错误（空指针�? " + errorMessage);
    }
    @ExceptionHandler(IndexOutOfBoundsException.class)
    public Result<Void> handleIndexOutOfBoundsException(IndexOutOfBoundsException ex) {
        String errorMessage = ex.getMessage();
        return Result.fail(500, "系统内部错误（数组越界）: " + errorMessage);
    }
    @ExceptionHandler(Exception.class)
    public Result<?> handleGeneralException(Exception ex) {
        return Result.fail(500, "系统内部未知错误: " + ex.getMessage());
    }
}

