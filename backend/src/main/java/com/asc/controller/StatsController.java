package com.asc.controller;

import com.asc.common.Result;
import com.asc.security.RequirePerm;
import com.asc.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/overview")
    @RequirePerm("stat:view")
    public Result<Map<String, Object>> overview() {
        return Result.ok(statsService.overview());
    }

    @GetMapping("/trend")
    @RequirePerm("stat:view")
    public Result<List<Map<String, Object>>> trend(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(statsService.trend(days));
    }

    @GetMapping("/course-distribution")
    @RequirePerm("stat:view")
    public Result<List<Map<String, Object>>> courseDistribution() {
        return Result.ok(statsService.courseDistribution());
    }

    @GetMapping("/class-activity")
    @RequirePerm("stat:view")
    public Result<List<Map<String, Object>>> classActivity() {
        return Result.ok(statsService.classActivity());
    }

    @GetMapping("/teacher-workload")
    @RequirePerm("stat:view")
    public Result<List<Map<String, Object>>> teacherWorkload() {
        return Result.ok(statsService.teacherWorkload());
    }

    @GetMapping("/summary")
    @RequirePerm("stat:view")
    public Result<Map<String, Object>> summary() {
        return Result.ok(statsService.simpleSummary());
    }

    @GetMapping("/export")
    @RequirePerm("stat:export")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "course") String type) {
        byte[] data = statsService.export(type);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=stats-" + type + ".csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(data);
    }
}
