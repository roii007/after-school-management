package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.dto.ExchangeDTO;
import com.asc.entity.ExchangeOrder;
import com.asc.entity.PickupLocation;
import com.asc.entity.Prize;
import com.asc.security.RequirePerm;
import com.asc.service.PointService;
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
public class RewardController {

    private final PointService pointService;

    @GetMapping("/prizes")
    public Result<PageResult<Prize>> prizes(PageQuery query) {
        return Result.ok(pointService.pagePrizes(query));
    }

    @PostMapping("/prizes")
    @RequirePerm("prize:list")
    public Result<Prize> createPrize(@RequestBody Prize prize) {
        prize.setId(null);
        return Result.ok(pointService.savePrize(prize));
    }

    @PutMapping("/prizes/{id}")
    @RequirePerm("prize:list")
    public Result<Prize> updatePrize(@PathVariable Long id, @RequestBody Prize prize) {
        prize.setId(id);
        return Result.ok(pointService.savePrize(prize));
    }

    @DeleteMapping("/prizes/{id}")
    @RequirePerm("prize:list")
    public Result<Void> deletePrize(@PathVariable Long id) {
        pointService.deletePrize(id);
        return Result.ok();
    }

    @GetMapping("/exchange-orders")
    @RequirePerm("order:audit")
    public Result<PageResult<Map<String, Object>>> orders(PageQuery query,
                                                          @RequestParam(required = false) Integer status) {
        return Result.ok(pointService.pageOrders(query, status));
    }

    @PutMapping("/exchange-orders/{id}/deliver")
    @RequirePerm("order:audit")
    public Result<Void> deliver(@PathVariable Long id) {
        pointService.deliverOrder(id);
        return Result.ok();
    }

    @PutMapping("/exchange-orders/{id}/handle")
    @RequirePerm("order:audit")
    public Result<Void> handle(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer status = Integer.valueOf(String.valueOf(body.get("status")));
        pointService.handleOrder(id, status, (String) body.get("remark"));
        return Result.ok();
    }

    @PostMapping("/exchange")
    public Result<ExchangeOrder> exchange(@Valid @RequestBody ExchangeDTO dto) {
        return Result.ok(pointService.exchange(dto));
    }

    @GetMapping("/pickup-locations")
    public Result<List<PickupLocation>> pickups() {
        return Result.ok(pointService.listPickups());
    }

    @PostMapping("/pickup-locations")
    @RequirePerm("prize:list")
    public Result<PickupLocation> createPickup(@RequestBody PickupLocation location) {
        location.setId(null);
        return Result.ok(pointService.savePickup(location));
    }

    @PutMapping("/pickup-locations/{id}")
    @RequirePerm("prize:list")
    public Result<PickupLocation> updatePickup(@PathVariable Long id, @RequestBody PickupLocation location) {
        location.setId(id);
        return Result.ok(pointService.savePickup(location));
    }

    @DeleteMapping("/pickup-locations/{id}")
    @RequirePerm("prize:list")
    public Result<Void> deletePickup(@PathVariable Long id) {
        pointService.deletePickup(id);
        return Result.ok();
    }
}
