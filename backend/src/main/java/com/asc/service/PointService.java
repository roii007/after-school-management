package com.asc.service;

import com.asc.common.BizException;
import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.dto.ExchangeDTO;
import com.asc.entity.ExchangeOrder;
import com.asc.entity.PickupLocation;
import com.asc.entity.PointAccount;
import com.asc.entity.PointLog;
import com.asc.entity.Prize;
import com.asc.entity.SchoolClass;
import com.asc.entity.Student;
import com.asc.entity.SysConfig;
import com.asc.mapper.ExchangeOrderMapper;
import com.asc.mapper.PickupLocationMapper;
import com.asc.mapper.PointAccountMapper;
import com.asc.mapper.PointLogMapper;
import com.asc.mapper.PrizeMapper;
import com.asc.mapper.SchoolClassMapper;
import com.asc.mapper.StudentMapper;
import com.asc.mapper.SysConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PointService {

    private final PointAccountMapper accountMapper;
    private final PointLogMapper pointLogMapper;
    private final StudentMapper studentMapper;
    private final PrizeMapper prizeMapper;
    private final ExchangeOrderMapper orderMapper;
    private final PickupLocationMapper pickupMapper;
    private final SysConfigMapper configMapper;
    private final SchoolClassMapper classMapper;

    public Map<String, Object> getRules() {
        Map<String, Object> rules = new LinkedHashMap<>();
        rules.put("workApproved", configInt("point.work.approved", 10));
        rules.put("commentA", configInt("point.comment.A", 15));
        rules.put("commentB", configInt("point.comment.B", 10));
        rules.put("commentC", configInt("point.comment.C", 5));
        return rules;
    }

    public void updateRules(Map<String, Object> body) {
        upsertConfig("point.work.approved", body.get("workApproved"), "作品审核通过积分");
        upsertConfig("point.comment.A", body.get("commentA"), "点评 A 级积分");
        upsertConfig("point.comment.B", body.get("commentB"), "点评 B 级积分");
        upsertConfig("point.comment.C", body.get("commentC"), "点评 C 级积分");
    }

    public int commentScore(String level) {
        if ("A".equalsIgnoreCase(level)) {
            return configInt("point.comment.A", 15);
        }
        if ("C".equalsIgnoreCase(level)) {
            return configInt("point.comment.C", 5);
        }
        return configInt("point.comment.B", 10);
    }

    public int workApprovedScore() {
        return configInt("point.work.approved", 10);
    }

    @Transactional(rollbackFor = Exception.class)
    public PointAccount award(Long studentId, int change, String bizType, String reason, Long refId, String operator) {
        if (change == 0) {
            throw new BizException("积分变动不能为 0");
        }
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        PointAccount account = accountMapper.selectOne(new LambdaQueryWrapper<PointAccount>()
                .eq(PointAccount::getStudentId, studentId));
        if (account == null) {
            account = new PointAccount();
            account.setStudentId(studentId);
            account.setBalance(0);
            account.setTotalGain(0);
            account.setTotalUse(0);
            accountMapper.insert(account);
        }
        int balance = (account.getBalance() == null ? 0 : account.getBalance()) + change;
        if (balance < 0) {
            throw new BizException("积分余额不足");
        }
        PointAccount update = new PointAccount();
        update.setId(account.getId());
        update.setBalance(balance);
        update.setTotalGain((account.getTotalGain() == null ? 0 : account.getTotalGain()) + Math.max(change, 0));
        update.setTotalUse((account.getTotalUse() == null ? 0 : account.getTotalUse()) + Math.max(-change, 0));
        accountMapper.updateById(update);

        Student studentUpdate = new Student();
        studentUpdate.setId(studentId);
        studentUpdate.setPoints(balance);
        studentMapper.updateById(studentUpdate);

        PointLog log = new PointLog();
        log.setStudentId(studentId);
        log.setChange(change);
        log.setBalance(balance);
        log.setBizType(bizType);
        log.setReason(reason);
        log.setRefId(refId);
        log.setOperator(operator == null ? "系统" : operator);
        pointLogMapper.insert(log);
        return update;
    }

    public PageResult<Map<String, Object>> pageLogs(PageQuery query, Long studentId) {
        LambdaQueryWrapper<PointLog> wrapper = new LambdaQueryWrapper<PointLog>()
                .eq(studentId != null, PointLog::getStudentId, studentId)
                .eq(StringUtils.hasText(query.getBizType()), PointLog::getBizType, query.getBizType())
                .and(StringUtils.hasText(query.getKeyword()), w -> {
                    w.like(PointLog::getReason, query.getKeyword());
                    List<Long> studentIds = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                                    .like(Student::getStudentName, query.getKeyword())).stream()
                            .map(Student::getId).collect(Collectors.toList());
                    if (!studentIds.isEmpty()) {
                        w.or().in(PointLog::getStudentId, studentIds);
                    }
                })
                .orderByDesc(PointLog::getId);
        Page<PointLog> page = pointLogMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (PointLog log : page.getRecords()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", log.getId());
            map.put("studentId", log.getStudentId());
            Student student = studentMapper.selectById(log.getStudentId());
            map.put("studentName", student == null ? null : student.getStudentName());
            map.put("change", log.getChange());
            map.put("balance", log.getBalance());
            map.put("bizType", log.getBizType());
            map.put("reason", log.getReason());
            map.put("operator", log.getOperator());
            map.put("createTime", log.getCreateTime());
            map.put("createdAt", log.getCreateTime());
            records.add(map);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<Map<String, Object>> pageAccounts(PageQuery query) {
        LambdaQueryWrapper<PointAccount> wrapper = new LambdaQueryWrapper<PointAccount>()
                .orderByDesc(PointAccount::getBalance);
        Page<PointAccount> page = accountMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (PointAccount account : page.getRecords()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", account.getId());
            map.put("studentId", account.getStudentId());
            Student student = studentMapper.selectById(account.getStudentId());
            if (student != null) {
                map.put("studentNo", student.getStudentNo());
                map.put("studentName", student.getStudentName());
                map.put("classId", student.getClassId());
            }
            map.put("balance", account.getBalance());
            map.put("totalGain", account.getTotalGain());
            map.put("totalUse", account.getTotalUse());
            records.add(map);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public List<Map<String, Object>> rank(int limit) {
        List<Student> students = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                .orderByDesc(Student::getPoints).last("limit " + Math.max(1, Math.min(limit, 100))));
        List<Map<String, Object>> list = new ArrayList<>();
        int index = 1;
        for (Student s : students) {
            Map<String, Object> map = new HashMap<>();
            map.put("rank", index++);
            map.put("studentId", s.getId());
            map.put("studentName", s.getStudentName());
            map.put("studentNo", s.getStudentNo());
            SchoolClass clazz = s.getClassId() == null ? null : classMapper.selectById(s.getClassId());
            map.put("className", clazz == null ? null : clazz.getClassName());
            map.put("points", s.getPoints());
            list.add(map);
        }
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public void adjust(Long studentId, int change, String reason) {
        award(studentId, change, change > 0 ? "MANUAL_ADD" : "MANUAL_DEDUCT",
                StringUtils.hasText(reason) ? reason : "管理员调整", null, "管理员");
    }

    public PageResult<Prize> pagePrizes(PageQuery query) {
        LambdaQueryWrapper<Prize> wrapper = new LambdaQueryWrapper<Prize>()
                .like(StringUtils.hasText(query.getKeyword()), Prize::getPrizeName, query.getKeyword())
                .eq(query.getStatus() != null, Prize::getStatus, query.getStatus())
                .orderByAsc(Prize::getPoints);
        return PageResult.of(prizeMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper));
    }

    public Prize savePrize(Prize prize) {
        if (prize.getId() == null) {
            prize.setSold(0);
            prize.setStatus(prize.getStatus() == null ? 1 : prize.getStatus());
            prizeMapper.insert(prize);
        } else {
            prizeMapper.updateById(prize);
        }
        return prize;
    }

    public void deletePrize(Long id) {
        prizeMapper.deleteById(id);
    }

    public PageResult<Map<String, Object>> pageOrders(PageQuery query, Integer status) {
        LambdaQueryWrapper<ExchangeOrder> wrapper = new LambdaQueryWrapper<ExchangeOrder>()
                .eq(status != null, ExchangeOrder::getStatus, status)
                .and(StringUtils.hasText(query.getKeyword()), w -> {
                    w.like(ExchangeOrder::getOrderNo, query.getKeyword());
                    List<Long> studentIds = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                                    .like(Student::getStudentName, query.getKeyword())).stream()
                            .map(Student::getId).collect(Collectors.toList());
                    if (!studentIds.isEmpty()) {
                        w.or().in(ExchangeOrder::getStudentId, studentIds);
                    }
                    List<Long> prizeIds = prizeMapper.selectList(new LambdaQueryWrapper<Prize>()
                                    .like(Prize::getPrizeName, query.getKeyword())).stream()
                            .map(Prize::getId).collect(Collectors.toList());
                    if (!prizeIds.isEmpty()) {
                        w.or().in(ExchangeOrder::getPrizeId, prizeIds);
                    }
                })
                .orderByDesc(ExchangeOrder::getId);
        Page<ExchangeOrder> page = orderMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (ExchangeOrder order : page.getRecords()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("studentId", order.getStudentId());
            Student student = studentMapper.selectById(order.getStudentId());
            map.put("studentName", student == null ? null : student.getStudentName());
            map.put("studentNo", student == null ? null : student.getStudentNo());
            map.put("prizeId", order.getPrizeId());
            Prize prize = prizeMapper.selectById(order.getPrizeId());
            map.put("prizeName", prize == null ? null : prize.getPrizeName());
            map.put("points", order.getPoints());
            map.put("pickupId", order.getPickupId());
            PickupLocation pickup = order.getPickupId() == null ? null : pickupMapper.selectById(order.getPickupId());
            map.put("pickupName", pickup == null ? null : pickup.getLocationName());
            map.put("status", order.getStatus());
            map.put("remark", order.getRemark());
            map.put("handledAt", order.getHandledAt());
            map.put("createTime", order.getCreateTime());
            records.add(map);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public ExchangeOrder exchange(ExchangeDTO dto) {
        Student student = studentMapper.selectById(dto.getStudentId());
        if (student == null) {
            throw new BizException("学生不存在");
        }
        Prize prize = prizeMapper.selectById(dto.getPrizeId());
        if (prize == null || !Objects.equals(prize.getStatus(), 1)) {
            throw new BizException("奖品不存在或已下架");
        }
        if (prize.getStock() == null || prize.getStock() <= 0) {
            throw new BizException("奖品库存不足");
        }
        PointAccount account = accountMapper.selectOne(new LambdaQueryWrapper<PointAccount>()
                .eq(PointAccount::getStudentId, dto.getStudentId()));
        int balance = account == null || account.getBalance() == null ? 0 : account.getBalance();
        if (balance < prize.getPoints()) {
            throw new BizException("积分不足，当前 " + balance + " 分");
        }
        ExchangeOrder order = new ExchangeOrder();
        order.setOrderNo("EX" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100, 999));
        order.setStudentId(dto.getStudentId());
        order.setPrizeId(dto.getPrizeId());
        order.setPoints(prize.getPoints());
        order.setPickupId(dto.getPickupId());
        order.setStatus(0);
        orderMapper.insert(order);
        return order;
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleOrder(Long id, Integer status, String remark) {
        ExchangeOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!Objects.equals(order.getStatus(), 0)) {
            throw new BizException("订单已处理");
        }
        if (!Objects.equals(status, 1) && !Objects.equals(status, 3)) {
            throw new BizException("处理结果不合法");
        }
        ExchangeOrder update = new ExchangeOrder();
        update.setId(id);
        update.setStatus(status);
        update.setRemark(remark);
        update.setHandledAt(LocalDateTime.now());
        orderMapper.updateById(update);
        if (Objects.equals(status, 1)) {
            award(order.getStudentId(), -order.getPoints(), "EXCHANGE", "兑换奖品", order.getId(), "管理员");
            Prize prize = prizeMapper.selectById(order.getPrizeId());
            if (prize != null) {
                Prize p = new Prize();
                p.setId(prize.getId());
                p.setStock(Math.max(0, (prize.getStock() == null ? 0 : prize.getStock()) - 1));
                p.setSold((prize.getSold() == null ? 0 : prize.getSold()) + 1);
                prizeMapper.updateById(p);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deliverOrder(Long id) {
        ExchangeOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!Objects.equals(order.getStatus(), 1)) {
            throw new BizException("订单未通过审核，暂不可领取");
        }
        ExchangeOrder update = new ExchangeOrder();
        update.setId(id);
        update.setStatus(2);
        update.setHandledAt(LocalDateTime.now());
        orderMapper.updateById(update);
    }

    public List<PickupLocation> listPickups() {
        return pickupMapper.selectList(new LambdaQueryWrapper<PickupLocation>()
                .orderByAsc(PickupLocation::getId));
    }

    public PickupLocation savePickup(PickupLocation location) {
        if (location.getId() == null) {
            location.setStatus(location.getStatus() == null ? 1 : location.getStatus());
            pickupMapper.insert(location);
        } else {
            pickupMapper.updateById(location);
        }
        return location;
    }

    public void deletePickup(Long id) {
        pickupMapper.deleteById(id);
    }

    private int configInt(String key, int defaultValue) {
        SysConfig config = configMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key).last("limit 1"));
        if (config == null || config.getConfigValue() == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(config.getConfigValue().trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private void upsertConfig(String key, Object value, String remark) {
        if (value == null) {
            return;
        }
        SysConfig config = configMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key).last("limit 1"));
        String text = String.valueOf(value);
        if (config == null) {
            SysConfig c = new SysConfig();
            c.setConfigKey(key);
            c.setConfigValue(text);
            c.setRemark(remark);
            configMapper.insert(c);
        } else {
            SysConfig c = new SysConfig();
            c.setId(config.getId());
            c.setConfigValue(text);
            configMapper.updateById(c);
        }
    }
}
