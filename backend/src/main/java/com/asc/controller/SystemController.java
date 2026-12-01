package com.asc.controller;

import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.common.Result;
import com.asc.dto.RoleSaveDTO;
import com.asc.dto.UserSaveDTO;
import com.asc.entity.SysConfig;
import com.asc.entity.SysDict;
import com.asc.entity.SysDictItem;
import com.asc.entity.SysLoginLog;
import com.asc.entity.SysOperationLog;
import com.asc.entity.SysPermission;
import com.asc.entity.SysRole;
import com.asc.entity.SysUser;
import com.asc.security.RequirePerm;
import com.asc.service.SystemService;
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
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {

    private final SystemService systemService;

    // ---------------- 用户 ----------------

    @GetMapping("/users")
    @RequirePerm("system:user:list")
    public Result<PageResult<Map<String, Object>>> users(PageQuery query) {
        return Result.ok(systemService.pageUsers(query));
    }

    @PostMapping("/users")
    @RequirePerm("system:user:list")
    public Result<SysUser> createUser(@Valid @RequestBody UserSaveDTO dto) {
        dto.setId(null);
        return Result.ok(systemService.saveUser(dto));
    }

    @PutMapping("/users/{id}")
    @RequirePerm("system:user:list")
    public Result<SysUser> updateUser(@PathVariable Long id, @Valid @RequestBody UserSaveDTO dto) {
        dto.setId(id);
        return Result.ok(systemService.saveUser(dto));
    }

    @DeleteMapping("/users/{id}")
    @RequirePerm("system:user:list")
    public Result<Void> deleteUser(@PathVariable Long id) {
        systemService.deleteUser(id);
        return Result.ok();
    }

    @PutMapping("/users/{id}/reset-password")
    @RequirePerm("system:user:list")
    public Result<Void> resetPassword(@PathVariable Long id) {
        systemService.resetPassword(id);
        return Result.ok();
    }

    @PutMapping("/users/{id}/status")
    @RequirePerm("system:user:list")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        systemService.updateStatus(id, body.getOrDefault("status", 1));
        return Result.ok();
    }

    // ---------------- 角色与权限 ----------------

    @GetMapping("/roles")
    @RequirePerm("system:role:list")
    public Result<List<Map<String, Object>>> roles() {
        return Result.ok(systemService.listRoles());
    }

    @PostMapping("/roles")
    @RequirePerm("system:role:list")
    public Result<SysRole> createRole(@Valid @RequestBody RoleSaveDTO dto) {
        dto.setId(null);
        return Result.ok(systemService.saveRole(dto));
    }

    @PutMapping("/roles/{id}")
    @RequirePerm("system:role:list")
    public Result<SysRole> updateRole(@PathVariable Long id, @Valid @RequestBody RoleSaveDTO dto) {
        dto.setId(id);
        return Result.ok(systemService.saveRole(dto));
    }

    @DeleteMapping("/roles/{id}")
    @RequirePerm("system:role:list")
    public Result<Void> deleteRole(@PathVariable Long id) {
        systemService.deleteRole(id);
        return Result.ok();
    }

    @PutMapping("/roles/{id}/permissions")
    @RequirePerm("system:role:list")
    public Result<Void> assignPermissions(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        systemService.assignPermissions(id, body.get("permissionIds"));
        return Result.ok();
    }

    @GetMapping("/permissions/tree")
    public Result<List<SysPermission>> permissionTree() {
        return Result.ok(systemService.permissionTree());
    }

    // ---------------- 数据字典 ----------------

    @GetMapping("/dicts")
    public Result<List<SysDict>> dicts() {
        return Result.ok(systemService.listDicts());
    }

    @PostMapping("/dicts")
    @RequirePerm("system:dict:list")
    public Result<SysDict> createDict(@RequestBody SysDict dict) {
        dict.setId(null);
        return Result.ok(systemService.saveDict(dict));
    }

    @PutMapping("/dicts/{id}")
    @RequirePerm("system:dict:list")
    public Result<SysDict> updateDict(@PathVariable Long id, @RequestBody SysDict dict) {
        dict.setId(id);
        return Result.ok(systemService.saveDict(dict));
    }

    @DeleteMapping("/dicts/{id}")
    @RequirePerm("system:dict:list")
    public Result<Void> deleteDict(@PathVariable Long id) {
        systemService.deleteDict(id);
        return Result.ok();
    }

    @GetMapping("/dicts/{dictId}/items")
    public Result<List<SysDictItem>> dictItems(@PathVariable Long dictId) {
        return Result.ok(systemService.listDictItems(dictId));
    }

    @PostMapping("/dict-items")
    @RequirePerm("system:dict:list")
    public Result<SysDictItem> createDictItem(@RequestBody SysDictItem item) {
        item.setId(null);
        return Result.ok(systemService.saveDictItem(item));
    }

    @PutMapping("/dict-items/{id}")
    @RequirePerm("system:dict:list")
    public Result<SysDictItem> updateDictItem(@PathVariable Long id, @RequestBody SysDictItem item) {
        item.setId(id);
        return Result.ok(systemService.saveDictItem(item));
    }

    @DeleteMapping("/dict-items/{id}")
    @RequirePerm("system:dict:list")
    public Result<Void> deleteDictItem(@PathVariable Long id) {
        systemService.deleteDictItem(id);
        return Result.ok();
    }

    // ---------------- 日志与参数 ----------------

    @GetMapping("/logs/operation")
    @RequirePerm("system:log:list")
    public Result<PageResult<SysOperationLog>> operationLogs(PageQuery query) {
        return Result.ok(systemService.pageOperationLogs(query));
    }

    @GetMapping("/logs/login")
    @RequirePerm("system:log:list")
    public Result<PageResult<SysLoginLog>> loginLogs(PageQuery query) {
        return Result.ok(systemService.pageLoginLogs(query));
    }

    @GetMapping("/logs/bind")
    @RequirePerm("system:log:list")
    public Result<PageResult<Map<String, Object>>> bindLogs(PageQuery query) {
        return Result.ok(systemService.pageBindLogs(query));
    }

    @GetMapping("/configs")
    @RequirePerm("system:log:list")
    public Result<List<SysConfig>> configs() {
        return Result.ok(systemService.listConfigs());
    }

    @PutMapping("/configs/{id}")
    @RequirePerm("system:log:list")
    public Result<Void> updateConfig(@PathVariable Long id, @RequestBody SysConfig config) {
        config.setId(id);
        systemService.updateConfig(config);
        return Result.ok();
    }
}
