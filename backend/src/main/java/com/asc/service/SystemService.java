package com.asc.service;

import com.asc.common.BizException;
import com.asc.common.PageQuery;
import com.asc.common.PageResult;
import com.asc.dto.RoleSaveDTO;
import com.asc.dto.UserSaveDTO;
import com.asc.entity.BindLog;
import com.asc.entity.School;
import com.asc.entity.Student;
import com.asc.entity.SysConfig;
import com.asc.entity.SysDict;
import com.asc.entity.SysDictItem;
import com.asc.entity.SysLoginLog;
import com.asc.entity.SysOperationLog;
import com.asc.entity.SysPermission;
import com.asc.entity.SysRole;
import com.asc.entity.SysRolePermission;
import com.asc.entity.SysUser;
import com.asc.entity.SysUserRole;
import com.asc.mapper.BindLogMapper;
import com.asc.mapper.SchoolMapper;
import com.asc.mapper.StudentMapper;
import com.asc.mapper.SysConfigMapper;
import com.asc.mapper.SysDictItemMapper;
import com.asc.mapper.SysDictMapper;
import com.asc.mapper.SysLoginLogMapper;
import com.asc.mapper.SysOperationLogMapper;
import com.asc.mapper.SysPermissionMapper;
import com.asc.mapper.SysRoleMapper;
import com.asc.mapper.SysRolePermissionMapper;
import com.asc.mapper.SysUserMapper;
import com.asc.mapper.SysUserRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SystemService {

    private static final String DEFAULT_PASSWORD = "123456";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysDictMapper dictMapper;
    private final SysDictItemMapper dictItemMapper;
    private final SysOperationLogMapper operationLogMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final SysConfigMapper configMapper;
    private final SchoolMapper schoolMapper;
    private final StudentMapper studentMapper;
    private final BindLogMapper bindLogMapper;

    public PageResult<Map<String, Object>> pageUsers(PageQuery query) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .and(StringUtils.hasText(query.getKeyword()), w -> w
                        .like(SysUser::getUsername, query.getKeyword())
                        .or().like(SysUser::getRealName, query.getKeyword()))
                .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus())
                .orderByAsc(SysUser::getId);
        Page<SysUser> page = userMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        Map<Long, SysRole> allRoles = new HashMap<>();
        for (SysRole role : roleMapper.selectList(null)) {
            allRoles.put(role.getId(), role);
        }
        List<Map<String, Object>> records = new ArrayList<>();
        for (SysUser user : page.getRecords()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", user.getId());
            map.put("username", user.getUsername());
            map.put("realName", user.getRealName());
            map.put("phone", user.getPhone());
            map.put("avatar", user.getAvatar());
            map.put("schoolId", user.getSchoolId());
            if (user.getSchoolId() != null) {
                School school = schoolMapper.selectById(user.getSchoolId());
                map.put("schoolName", school == null ? null : school.getSchoolName());
            }
            map.put("status", user.getStatus());
            map.put("lastLoginAt", user.getLastLoginAt());
            map.put("createTime", user.getCreateTime());
            List<Long> roleIds = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                            .eq(SysUserRole::getUserId, user.getId())).stream()
                    .map(SysUserRole::getRoleId).collect(Collectors.toList());
            map.put("roleIds", roleIds);
            map.put("roleNames", roleIds.stream().map(allRoles::get).filter(Objects::nonNull)
                    .map(SysRole::getRoleName).collect(Collectors.toList()));
            map.put("roleCodes", roleIds.stream().map(allRoles::get).filter(Objects::nonNull)
                    .map(SysRole::getRoleCode).collect(Collectors.toList()));
            records.add(map);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public SysUser saveUser(UserSaveDTO dto) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername())
                .ne(dto.getId() != null, SysUser::getId, dto.getId()));
        if (exists != null && exists > 0) {
            throw new BizException("登录账号已存在");
        }
        SysUser user = new SysUser();
        user.setId(dto.getId());
        user.setUsername(dto.getUsername());
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setAvatar(dto.getAvatar());
        user.setSchoolId(dto.getSchoolId());
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        if (dto.getId() == null) {
            String pwd = StringUtils.hasText(dto.getPassword()) ? dto.getPassword() : DEFAULT_PASSWORD;
            user.setPassword(DigestUtils.md5DigestAsHex(pwd.getBytes(StandardCharsets.UTF_8)));
            userMapper.insert(user);
        } else {
            if (StringUtils.hasText(dto.getPassword())) {
                user.setPassword(DigestUtils.md5DigestAsHex(dto.getPassword().getBytes(StandardCharsets.UTF_8)));
            }
            userMapper.updateById(user);
        }
        if (dto.getRoleIds() != null) {
            userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getId()));
            for (Long roleId : dto.getRoleIds()) {
                SysUserRole relation = new SysUserRole();
                relation.setUserId(user.getId());
                relation.setRoleId(roleId);
                userRoleMapper.insert(relation);
            }
        }
        return user;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        if (Objects.equals(id, 1L)) {
            throw new BizException("超级管理员不可删除");
        }
        userMapper.deleteById(id);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
    }

    public void resetPassword(Long id) {
        SysUser update = new SysUser();
        update.setId(id);
        update.setPassword(DigestUtils.md5DigestAsHex(DEFAULT_PASSWORD.getBytes(StandardCharsets.UTF_8)));
        userMapper.updateById(update);
    }

    public void updateStatus(Long id, Integer status) {
        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        userMapper.updateById(update);
    }

    public List<Map<String, Object>> listRoles() {
        List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (SysRole role : roles) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", role.getId());
            map.put("roleName", role.getRoleName());
            map.put("roleCode", role.getRoleCode());
            map.put("description", role.getDescription());
            map.put("dataScope", role.getDataScope());
            map.put("status", role.getStatus());
            map.put("permissionIds", rolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                            .eq(SysRolePermission::getRoleId, role.getId())).stream()
                    .map(SysRolePermission::getPermissionId).collect(Collectors.toList()));
            Long userCount = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                    .eq(SysUserRole::getRoleId, role.getId()));
            map.put("userCount", userCount == null ? 0 : userCount);
            list.add(map);
        }
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public SysRole saveRole(RoleSaveDTO dto) {
        SysRole role = new SysRole();
        role.setId(dto.getId());
        role.setRoleName(dto.getRoleName());
        role.setRoleCode(dto.getRoleCode());
        role.setDescription(dto.getDescription());
        role.setDataScope(dto.getDataScope() == null ? 1 : dto.getDataScope());
        role.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        if (dto.getId() == null) {
            roleMapper.insert(role);
        } else {
            roleMapper.updateById(role);
            rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                    .eq(SysRolePermission::getRoleId, dto.getId()));
        }
        for (Long permId : dto.getPermissionIds()) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleId(role.getId());
            rp.setPermissionId(permId);
            rolePermissionMapper.insert(rp);
        }
        return role;
    }

    public void deleteRole(Long id) {
        if (id != null && id <= 5) {
            throw new BizException("内置角色不可删除");
        }
        roleMapper.deleteById(id);
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
    }

    public void assignPermissions(Long roleId, List<Long> permissionIds) {
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        if (permissionIds == null) {
            return;
        }
        for (Long permId : permissionIds) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleId(roleId);
            rp.setPermissionId(permId);
            rolePermissionMapper.insert(rp);
        }
    }

    public List<SysPermission> permissionTree() {
        List<SysPermission> all = permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getSort));
        Map<Long, SysPermission> map = new LinkedHashMap<>();
        for (SysPermission p : all) {
            p.setChildren(new ArrayList<>());
            map.put(p.getId(), p);
        }
        List<SysPermission> roots = new ArrayList<>();
        for (SysPermission p : all) {
            if (p.getParentId() == null || p.getParentId() == 0) {
                roots.add(p);
            } else {
                SysPermission parent = map.get(p.getParentId());
                if (parent == null) {
                    roots.add(p);
                } else {
                    parent.getChildren().add(p);
                }
            }
        }
        roots.sort(Comparator.comparing(p -> p.getSort() == null ? 0 : p.getSort()));
        return roots;
    }

    public PageResult<SysOperationLog> pageOperationLogs(PageQuery query) {
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<SysOperationLog>()
                .like(StringUtils.hasText(query.getKeyword()), SysOperationLog::getUsername, query.getKeyword())
                .orderByDesc(SysOperationLog::getId);
        return PageResult.of(operationLogMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper));
    }

    public PageResult<SysLoginLog> pageLoginLogs(PageQuery query) {
        LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<SysLoginLog>()
                .like(StringUtils.hasText(query.getKeyword()), SysLoginLog::getUsername, query.getKeyword())
                .orderByDesc(SysLoginLog::getId);
        return PageResult.of(loginLogMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper));
    }

    public PageResult<Map<String, Object>> pageBindLogs(PageQuery query) {
        LambdaQueryWrapper<BindLog> wrapper = new LambdaQueryWrapper<BindLog>()
                .like(StringUtils.hasText(query.getKeyword()), BindLog::getStudentNo, query.getKeyword())
                .orderByDesc(BindLog::getId);
        Page<BindLog> page = bindLogMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (BindLog log : page.getRecords()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", log.getId());
            map.put("studentId", log.getStudentId());
            Student student = log.getStudentId() == null ? null : studentMapper.selectById(log.getStudentId());
            map.put("studentName", student == null ? null : student.getStudentName());
            map.put("studentNo", log.getStudentNo());
            map.put("guardian", log.getGuardian());
            map.put("phone", log.getPhone());
            map.put("status", log.getStatus());
            map.put("createTime", log.getCreateTime());
            records.add(map);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public List<SysDict> listDicts() {
        return dictMapper.selectList(new LambdaQueryWrapper<SysDict>().orderByAsc(SysDict::getId));
    }

    public SysDict saveDict(SysDict dict) {
        if (dict.getId() == null) {
            dict.setStatus(dict.getStatus() == null ? 1 : dict.getStatus());
            dictMapper.insert(dict);
        } else {
            dictMapper.updateById(dict);
        }
        return dict;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteDict(Long id) {
        dictMapper.deleteById(id);
        dictItemMapper.delete(new LambdaQueryWrapper<SysDictItem>().eq(SysDictItem::getDictId, id));
    }

    public List<SysDictItem> listDictItems(Long dictId) {
        return dictItemMapper.selectList(new LambdaQueryWrapper<SysDictItem>()
                .eq(SysDictItem::getDictId, dictId).orderByAsc(SysDictItem::getSort));
    }

    public SysDictItem saveDictItem(SysDictItem item) {
        if (item.getId() == null) {
            item.setStatus(item.getStatus() == null ? 1 : item.getStatus());
            item.setSort(item.getSort() == null ? 0 : item.getSort());
            dictItemMapper.insert(item);
        } else {
            dictItemMapper.updateById(item);
        }
        return item;
    }

    public void deleteDictItem(Long id) {
        dictItemMapper.deleteById(id);
    }

    public List<SysConfig> listConfigs() {
        return configMapper.selectList(new LambdaQueryWrapper<SysConfig>().orderByAsc(SysConfig::getId));
    }

    public void updateConfig(SysConfig config) {
        configMapper.updateById(config);
    }
}
