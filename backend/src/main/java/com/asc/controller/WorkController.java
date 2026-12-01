package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.dto.AuditDTO;
import com.asc.dto.WorkSubmitDTO;
import com.asc.entity.Work;
import com.asc.security.RequirePerm;
import com.asc.service.ContentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/works")
@RequiredArgsConstructor
public class WorkController {

    private final ContentService contentService;

    @GetMapping
    @RequirePerm({"work:audit", "comment:list"})
    public Result<PageResult<Map<String, Object>>> list(PageQuery query,
                                                        @RequestParam(required = false) Long studentId) {
        return Result.ok(contentService.pageWorks(query, studentId));
    }

    @GetMapping("/{id}")
    @RequirePerm({"work:audit", "comment:list"})
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(contentService.getWork(id));
    }

    @PostMapping
    @RequirePerm({"work:audit", "comment:list"})
    public Result<Work> submit(@Valid @RequestBody WorkSubmitDTO dto) {
        return Result.ok(contentService.submitWork(dto));
    }

    @PostMapping("/{id}/audit")
    @RequirePerm("work:audit")
    public Result<Map<String, Object>> audit(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        return Result.ok(contentService.auditWork(id, dto));
    }

    @DeleteMapping("/{id}")
    @RequirePerm("work:audit")
    public Result<Void> delete(@PathVariable Long id) {
        contentService.deleteWork(id);
        return Result.ok();
    }
}
