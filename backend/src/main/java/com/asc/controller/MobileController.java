package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.dto.BindDTO;
import com.asc.dto.WorkSubmitDTO;
import com.asc.entity.Work;
import com.asc.service.MobileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mobile")
@RequiredArgsConstructor
public class MobileController {

    private final MobileService mobileService;

    @PostMapping("/bind")
    public Result<Map<String, Object>> bind(@Valid @RequestBody BindDTO dto) {
        return Result.ok(mobileService.bind(dto));
    }

    @GetMapping("/parent/home")
    public Result<Map<String, Object>> parentHome() {
        return Result.ok(mobileService.parentHome());
    }

    @GetMapping("/parent/works")
    public Result<PageResult<Map<String, Object>>> parentWorks(@RequestParam Long studentId, PageQuery query) {
        return Result.ok(mobileService.parentWorks(studentId, query));
    }

    @GetMapping("/parent/points")
    public Result<Map<String, Object>> parentPoints(@RequestParam Long studentId) {
        return Result.ok(mobileService.parentPoints(studentId));
    }

    @GetMapping("/teacher/home")
    public Result<Map<String, Object>> teacherHome() {
        return Result.ok(mobileService.teacherHome());
    }

    @GetMapping("/teacher/classes")
    public Result<List<Map<String, Object>>> teacherClasses() {
        return Result.ok(mobileService.teacherClasses());
    }

    @GetMapping("/teacher/class/{classId}/works")
    public Result<PageResult<Map<String, Object>>> classWorks(@PathVariable Long classId,
                                                              @RequestParam(required = false) Integer status) {
        return Result.ok(mobileService.classWorks(classId, status));
    }

    @PostMapping("/works")
    public Result<Work> submit(@Valid @RequestBody WorkSubmitDTO dto) {
        return Result.ok(mobileService.submitWork(dto));
    }
}
