package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.dto.CommentDTO;
import com.asc.entity.CommentTemplate;
import com.asc.entity.TeacherComment;
import com.asc.security.RequirePerm;
import com.asc.service.ContentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController {

    private final ContentService contentService;

    @GetMapping("/comments")
    @RequirePerm("comment:list")
    public Result<PageResult<Map<String, Object>>> comments(PageQuery query,
                                                            @RequestParam(required = false) Long workId,
                                                            @RequestParam(required = false) Long studentId) {
        return Result.ok(contentService.pageComments(query, workId, studentId));
    }

    @PostMapping("/comments")
    @RequirePerm("comment:list")
    public Result<TeacherComment> create(@Valid @RequestBody CommentDTO dto) {
        return Result.ok(contentService.createComment(dto));
    }

    @PutMapping("/comments/{id}")
    @RequirePerm("comment:list")
    public Result<Void> update(@PathVariable Long id, @RequestBody TeacherComment comment) {
        comment.setId(id);
        contentService.updateComment(comment);
        return Result.ok();
    }

    @DeleteMapping("/comments/{id}")
    @RequirePerm("comment:list")
    public Result<Void> delete(@PathVariable Long id) {
        contentService.deleteComment(id);
        return Result.ok();
    }

    @GetMapping("/comment-templates")
    public Result<List<CommentTemplate>> templates() {
        return Result.ok(contentService.listTemplates());
    }

    @PostMapping("/comment-templates")
    @RequirePerm("template:list")
    public Result<CommentTemplate> createTemplate(@RequestBody CommentTemplate template) {
        template.setId(null);
        return Result.ok(contentService.saveTemplate(template));
    }

    @PutMapping("/comment-templates/{id}")
    @RequirePerm("template:list")
    public Result<CommentTemplate> updateTemplate(@PathVariable Long id, @RequestBody CommentTemplate template) {
        template.setId(id);
        return Result.ok(contentService.saveTemplate(template));
    }

    @DeleteMapping("/comment-templates/{id}")
    @RequirePerm("template:list")
    public Result<Void> deleteTemplate(@PathVariable Long id) {
        contentService.deleteTemplate(id);
        return Result.ok();
    }
}
