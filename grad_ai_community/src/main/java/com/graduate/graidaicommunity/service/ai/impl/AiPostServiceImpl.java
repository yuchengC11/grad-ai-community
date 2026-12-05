package com.graduate.graidaicommunity.service.ai.impl;

import com.graduate.graidaicommunity.common.AiException;
import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.pojo.Post;
import com.graduate.graidaicommunity.service.PostService;
import com.graduate.graidaicommunity.service.ai.AiPostService;
import com.graduate.graidaicommunity.service.ai.DashScopeClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.RejectedExecutionException;


@Slf4j
@Service
public class AiPostServiceImpl implements AiPostService {

    @Resource
    private PostService postService;
    @Resource
    private DashScopeClient dashScopeClient;
    @Lazy
    @Resource
    private AiPostService selfProxy;

    @Override
    public Result<String> generatePostSummary(Long postId) {
        Post post = postService.getById(postId);
        if (post == null) {
            return Result.fail(400, "帖子不存在");
        }
        String content = post.getContent() == null ? "" : post.getContent().trim();
        String title = post.getTitle() == null ? "" : post.getTitle().trim();
        // 正文过短时直接给出固定回答，避免模型自行脑补内容
        if (content.length() < 15) {
            return Result.success("原文内容较少，暂无足够信息总结。");
        }
        String prompt = "帖子标题：" + title + "\n帖子正文：" + content;
        try {
            String res = dashScopeClient.chatCompletion(prompt, null, "summary", null);
            return Result.success(res);
        } catch (AiException e) {
            log.warn("AI总结降级, postId={}: {}", postId, e.getMessage());
            return Result.fail(503, e.getMessage());
        } catch (Exception e) {
            log.error("AI总结系统异常, postId={}", postId, e);
            return Result.fail(500, "系统繁忙");
        }
    }

    @Override
    public Result<String> generateAiComment(Long postId, String prompt) {
        Post post = postService.getById(postId);
        if (post == null) {
            return Result.fail(400, "帖子不存在");
        }
        String content = post.getContent() == null ? "" : post.getContent().trim();
        String fullPrompt = "帖子标题：" + post.getTitle() + "\n帖子正文：" + content
                + "\n\n用户对这条评论的要求：" + (prompt == null || prompt.trim().isEmpty() ? "写一条友好、切题的评论" : prompt);
        try {
            String res = dashScopeClient.chatCompletion(fullPrompt, null, "comment", null);
            return Result.success(res);
        } catch (AiException e) {
            log.warn("AI评论降级, postId={}: {}", postId, e.getMessage());
            return Result.fail(503, e.getMessage());
        } catch (Exception e) {
            log.error("AI评论系统异常, postId={}", postId, e);
            return Result.fail(500, "系统繁忙");
        }
    }

    @Override
    public Result<String> chat(String question, List<Map<String, String>> history, String persona) {
        if (question == null || question.trim().isEmpty()) {
            return Result.fail(400, "问题不能为空");
        }
        try {
            String fullPrompt = buildPrompt(question, persona);
            String answer = dashScopeClient.chatCompletion(fullPrompt, history, persona, null);
            return Result.success(cleanAiResponse(answer));
        } catch (AiException e) {
            log.warn("AI聊天降级: {}", e.getMessage());
            return Result.fail(503, e.getMessage());
        } catch (Exception e) {
            log.error("AI聊天系统异常", e);
            return Result.fail(500, "系统繁忙");
        }
    }

    @Override
    public SseEmitter streamChat(String question, List<Map<String, String>> history, String persona) {
        SseEmitter emitter = new SseEmitter(120000L);//长连接，2分钟超时
        // 通过 selfProxy（代理对象）调用，@Async 才会生效
        // 不能写 this.doStreamChat(...)，那样是内部调用，不走代理
        selfProxy.doStreamChat(emitter, question, history, persona);//关键：用代理对象调用
        return emitter;
    }

    @Async("aiExecutor")//异步线程池执行
    public void doStreamChat(SseEmitter emitter, String question,
                             List<Map<String, String>> history, String persona) {
        try {
            String fullPrompt = buildPrompt(question, persona);
            dashScopeClient.chatCompletion(
                    fullPrompt, history, persona,
                    (chunk) -> {     //每个流式分片回调
                        try {
                            String cleanChunk = chunk.replaceAll("[`•◆▶]+", "");
                            emitter.send(SseEmitter.event().data(cleanChunk));//推给前端
                        } catch (IOException e) {
                            log.warn("SSE发送失败，客户端可能已断开: {}", e.getMessage());
                            emitter.completeWithError(e);
                        }
                    }
            );
            emitter.send(SseEmitter.event().data("[DONE]"));//结束标记
            emitter.complete();
        } catch (AiException e) {
            log.warn("AI流式降级: {}", e.getMessage());
            safeSendAndComplete(emitter, "AI服务繁忙，请稍后再试");
        } catch (RejectedExecutionException e) {
            log.warn("AI线程池拒绝，触发限流: {}", e.getMessage());
            safeSendAndComplete(emitter, "AI服务繁忙，请稍后再试");//降级也要把错误推给前端
        } catch (Exception e) {
            log.error("AI流式系统异常", e);
            emitter.completeWithError(e);
        }
    }

    private void safeSendAndComplete(SseEmitter emitter, String msg) {
        try {
            emitter.send(SseEmitter.event().data(msg));
            emitter.complete();
        } catch (IOException ex) {
            emitter.completeWithError(ex);
        }
    }

    private String buildPrompt(String question, String persona) {
        // 回答风格与人格设定统一由 DashScopeClient 的 system prompt 负责，这里只传问题本身
        return "用户问题：" + question;
    }

    private String cleanAiResponse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "抱歉，AI 没有返回有效内容，请重试。";
        }
        // 只做基础清理：保留 Markdown 标记并修正常见排版问题，正文本身不删改
        String cleaned = text.trim()
                .replaceAll("\r\n", "\n")
                .replaceAll("\n{3,}", "\n\n");
        // 模型有时把列表/注意写在结论同一行，这里拆行，保证前端 Markdown 能正确渲染
        cleaned = cleaned.replaceAll("([。！？；])\\s*-\\s+", "$1\n\n- ");
        cleaned = cleaned.replaceAll("([。！？；])\\s*注意[：:]", "$1\n\n注意：");
        return cleaned;
    }
}
