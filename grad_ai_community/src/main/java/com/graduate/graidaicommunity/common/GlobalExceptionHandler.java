package com.graduate.graidaicommunity.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 参数校验失败 @Valid */
    @ExceptionHandler(BindException.class)
    public Result<?> handleBindException(BindException e) {
        String msg = e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        log.warn("参数校验失败: {}", msg);
        return Result.fail(400, msg);
    }

    /** 参数类型转换错误，字符串转数字失败，如id传字符串 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<?> handleTypeMismatch(MethodArgumentTypeMismatchException e){
        log.warn("参数类型错误: {}", e.getMessage());
        return Result.fail(400,"请求参数类型不正确");
    }

    /** 缺少必传参数 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<?> handleMissingParam(MissingServletRequestParameterException e){
        log.warn("缺少请求参数: {}", e.getParameterName());
        return Result.fail(400,"缺少参数："+e.getParameterName());
    }

    /** 请求方法不支持，如用 GET 调 POST 接口（BUG-014） */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<?> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("请求方法不支持: {}", e.getMethod());
        return Result.fail(405, "不支持的请求方法：" + e.getMethod());
    }

    /** Content-Type 不支持，如接口要求 JSON 却提交表单（BUG-014） */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public Result<?> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException e) {
        log.warn("不支持的Content-Type: {}", e.getContentType());
        return Result.fail(415, "不支持的请求格式，请使用 application/json");
    }

    /** 请求体缺失或 JSON 格式错误（BUG-014） */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<?> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败: {}", e.getMessage());
        return Result.fail(400, "请求体格式不正确");
    }

    /** 上传文件超过全局 multipart 限制（BUG-003） */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<?> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("上传文件超过大小限制: {}", e.getMessage());
        return Result.fail(400, "上传文件大小超出限制");
    }

    /** AI接口异常 */
    @ExceptionHandler(AiException.class)
    public Result<?> handleAiException(AiException e) {
        log.error("AI服务异常: {}", e.getMessage());
        return Result.fail(503, "AI服务繁忙，请稍后再试");
    }

    /** 其他未知异常兜底 */
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.fail(500, "系统繁忙，请稍后再试");
    }
}
