package org.example.ainovelplatform.common;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.example.ainovelplatform.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice // 2. 告诉 Spring，这是一个全局异常处理类
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidationException(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("参数校验失败: {}", msg);
        return Result.error(ErrorCode.PARAM_VALIDATION_FAILED.getCode(), msg);
    }

    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, msg={}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    // 4. 捕获所有其他未知的系统异常（比如空指针）
    @ExceptionHandler(Exception.class)
    public Result handleException(Exception e) {
        log.error("系统异常:", e); // 系统异常要把整个堆栈打印出来，方便我们排错
        return Result.error(ErrorCode.INTERNAL_ERROR);
    }
}

/*
前端 POST /auth/register {"username":"reader","password":"<自定义密码>"}
        │
        ▼
┌─ UserController.register() ─┐
│  userService.register(dto)   │
└──────────┬───────────────────┘
           │
           ▼
┌─ UserService.register() ──────────────────────┐
│  userMapper.selectOne(...) → existUser != null │
│  throw new BusinessException(400, "用户名已存在")  ◄── 💥 异常在此抛出
└──────────┬─────────────────────────────────────┘
           │ 异常向上抛
           ▼
┌─ Spring 框架 ──────────────────────────────────┐
│  捕获到 BusinessException，寻找匹配的 Handler     │
│  找到 GlobalExceptionHandler.handleBusinessException() │
└──────────┬─────────────────────────────────────┘
           │
           ▼
┌─ GlobalExceptionHandler ───────────────────────┐
│  @ExceptionHandler(BusinessException.class)     │
│  1. log.warn("业务异常: code=400, msg=用户名已存在") │
│  2. return Result.error(400, "用户名已存在")      │
└──────────┬─────────────────────────────────────┘
           │
           ▼
前端收到 JSON 响应：
{
    "code": 400,
    "msg": "用户名已存在",
    "data": null
}
*/