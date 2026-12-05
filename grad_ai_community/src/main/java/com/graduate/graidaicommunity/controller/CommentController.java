package com.graduate.graidaicommunity.controller;

import com.graduate.graidaicommunity.common.Result;
import com.graduate.graidaicommunity.service.CommentService;
import com.graduate.graidaicommunity.vo.CommentAddDTO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

@RestController
@RequestMapping("/comment")
public class CommentController {
    @Resource//Spring 自动注入 CategoryService 对象（业务层）
    private CommentService commentService;

      //发布评论
    @PostMapping("/add")
    public Result<?> add(@Valid @RequestBody CommentAddDTO dto) {
        return commentService.addComment(dto);
    }

    //分页获取指定帖子的评论
    @GetMapping("/list")
    public Result<?> list(@RequestParam Long postId,
                          @RequestParam(defaultValue = "1") Integer pageNum,
                          @RequestParam(defaultValue = "20") Integer pageSize) {
        return commentService.getCommentList(postId, pageNum, pageSize);
    }

    //我的评论（分页）
    @GetMapping("/my")
    public Result<?> myComments(@RequestParam(defaultValue = "1") Integer pageNum,
                                @RequestParam(defaultValue = "10") Integer pageSize) {
        return commentService.getMyComments(pageNum, pageSize);
    }

    //删除自己的评论
    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return commentService.deleteMyComment(id);
    }
}