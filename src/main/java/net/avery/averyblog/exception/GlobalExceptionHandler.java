package net.avery.averyblog.exception;

import net.avery.averyblog.common.Result;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    //自定义异常处理
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException ex) {
        return Result.fail(ex.getCode(), ex.getMessage());
    }

    //处理 @RequestBody 参数校验失败
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidationException(MethodArgumentNotValidException ex) {
        String errorMessage = ex.getBindingResult().getFieldError().getDefaultMessage();
        return Result.fail(400, errorMessage);
    }

    //处理 @RequestParam / @PathVariable 参数校验失败
    @ExceptionHandler(BindException.class)
    public Result<?> handleBindException(BindException ex) {
        String errorMessage = ex.getBindingResult().getFieldError().getDefaultMessage();
        return Result.fail(400, errorMessage);
    }

    //处理空指针异常
    @ExceptionHandler(NullPointerException.class)
    public Result<Void> handleNullPointerException(NullPointerException ex) {
        String errorMessage = ex.getMessage();
        return Result.fail(500, "系统内部错误（空指针）: " + errorMessage);
    }

    //处理数组越界异常
    @ExceptionHandler(IndexOutOfBoundsException.class)
    public Result<Void> handleIndexOutOfBoundsException(IndexOutOfBoundsException ex) {
        String errorMessage = ex.getMessage();
        return Result.fail(500, "系统内部错误（数组越界）: " + errorMessage);
    }

    //处理所有其它异常
    @ExceptionHandler(Exception.class)
    public Result<?> handleGeneralException(Exception ex) {
        return Result.fail(500, "系统内部未知错误: " + ex.getMessage());
    }

}
