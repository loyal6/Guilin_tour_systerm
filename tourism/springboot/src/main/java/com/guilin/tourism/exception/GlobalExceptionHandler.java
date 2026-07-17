package com.guilin.tourism.exception;

import com.guilin.tourism.common.Result;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import com.guilin.tourism.service.SecurityAuditService;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import com.guilin.tourism.util.AuditRequestUtil;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    @Resource private SecurityAuditService auditService;

    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusiness(BusinessException e, HttpServletRequest request) {
        failed(request);
        return Result.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<?> handleUnreadable(HttpServletRequest request) {
        failed(request);
        return Result.error(400, "请求参数格式错误");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public Result<?> handleConflict(HttpServletRequest request) {
        failed(request);
        return Result.error(409, "数据已存在或违反完整性约束");
    }

    @ExceptionHandler(RuntimeException.class)
    public Result<?> handleRuntime(RuntimeException e, HttpServletRequest request) {
        failed(request);
        log.error("Unhandled runtime exception: {}, traceId={}", e.getClass().getSimpleName(),
                AuditRequestUtil.traceId(request));
        auditService.record(request, "SYSTEM_ERROR", "CRITICAL", false, null,
                "未处理运行时异常：" + e.getClass().getSimpleName());
        return Result.error(500, "请求处理失败");
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<?> handleValidation(Exception e, HttpServletRequest request) {
        failed(request);
        String msg = e instanceof MethodArgumentNotValidException
                ? ((MethodArgumentNotValidException) e).getBindingResult().getFieldError().getDefaultMessage()
                : ((BindException) e).getBindingResult().getFieldError().getDefaultMessage();
        return Result.error(400, msg);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<?> handleMethodNotSupported(HttpServletRequest request) {
        failed(request);
        return Result.error(405, "请求方式不正确，请通过页面操作");
    }

    @ExceptionHandler(Exception.class)
    public Result<?> handleGeneral(Exception e, HttpServletRequest request) {
        failed(request);
        log.error("Unhandled exception: {}, traceId={}", e.getClass().getSimpleName(),
                AuditRequestUtil.traceId(request));
        auditService.record(request, "SYSTEM_ERROR", "CRITICAL", false, null,
                "未处理异常：" + e.getClass().getSimpleName());
        return Result.error(500, "服务器内部错误");
    }

    private void failed(HttpServletRequest request) {
        request.setAttribute("auditOutcomeSuccess", false);
    }
}
