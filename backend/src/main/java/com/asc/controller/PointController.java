package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.security.RequirePerm;
import com.asc.service.PointService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointController {

    private final PointService pointService;

    @GetMapping("/rules")
    public Result<Map<String, Object>> rules() {
        return Result.ok(pointService.getRules());
    }

    @PutMapping("/rules")
    @RequirePerm("point:rule")
    public Result<Void> updateRules(@RequestBody Map<String, Object> body) {
        pointService.updateRules(body);
        return Result.ok();
    }

    @GetMapping("/logs")
    @RequirePerm("point:rule")
    public Result<PageResult<Map<String, Object>>> logs(PageQuery query,
                                                        @RequestParam(required = false) Long studentId) {
        return Result.ok(pointService.pageLogs(query, studentId));
    }

    @GetMapping("/accounts")
    @RequirePerm("point:rule")
    public Result<PageResult<Map<String, Object>>> accounts(PageQuery query) {
        return Result.ok(pointService.pageAccounts(query));
    }

    @PostMapping("/adjust")
    @RequirePerm("point:rule")
    public Result<Void> adjust(@RequestBody Map<String, Object> body) {
        Long studentId = Long.valueOf(String.valueOf(body.get("studentId")));
        int change = Integer.parseInt(String.valueOf(body.get("change")));
        pointService.adjust(studentId, change, (String) body.get("reason"));
        return Result.ok();
    }

    @GetMapping("/rank")
    public Result<List<Map<String, Object>>> rank(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(pointService.rank(limit));
    }
}
