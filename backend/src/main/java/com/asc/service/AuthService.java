package com.asc.service;

import com.asc.common.BizException;
import com.asc.dto.LoginDTO;
import com.asc.entity.School;
import com.asc.entity.SysLoginLog;
import com.asc.entity.SysPermission;
import com.asc.entity.SysRole;
import com.asc.entity.SysRolePermission;
import com.asc.entity.SysUser;
import com.asc.entity.SysUserRole;
import com.asc.mapper.SchoolMapper;
import com.asc.mapper.SysLoginLogMapper;
import com.asc.mapper.SysPermissionMapper;
import com.asc.mapper.SysRoleMapper;
import com.asc.mapper.SysRolePermissionMapper;
import com.asc.mapper.SysUserMapper;
import com.asc.mapper.SysUserRoleMapper;
import com.asc.security.JwtUtil;
import com.asc.security.LoginUser;
import com.asc.security.UserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final SchoolMapper schoolMapper;
    private final JwtUtil jwtUtil;

    public Map<String, Object> login(LoginDTO dto, String ip, String device) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (user == null) {
            writeLoginLog(dto.getUsername(), ip, device, 0, "账号不存在");
            throw new BizException("账号或密码错误");
        }
        if (!Objects.equals(user.getStatus(), 1)) {
            writeLoginLog(dto.getUsername(), ip, device, 0, "账号已停用");
            throw new BizException("账号已停用，请联系管理员");
        }
        String md5 = DigestUtils.md5DigestAsHex(dto.getPassword().getBytes(StandardCharsets.UTF_8));
        if (!md5.equalsIgnoreCase(user.getPassword())) {
            writeLoginLog(dto.getUsername(), ip, device, 0, "密码错误");
            throw new BizException("账号或密码错误");
        }
        LoginUser loginUser = buildLoginUser(user);
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(update);
        writeLoginLog(user.getUsername(), ip, device, 1, "登录成功");

        Map<String, Object> result = new HashMap<>();
        result.put("token", jwtUtil.create(loginUser));
        result.put("tokenType", "Bearer");
        result.put("expiresIn", 12 * 3600);
        result.put("user", profile(loginUser));
        return result;
    }

    public Map<String, Object> wechatLogin(String openid, String nickName) {
        if (openid == null || openid.isBlank()) {
            throw new BizException("微信授权失败，缺少 openid");
        }
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, "parent01"));
        if (user == null) {
            throw new BizException("微信账号尚未关联系统用户");
        }
        LoginUser loginUser = buildLoginUser(user);
        Map<String, Object> result = new HashMap<>();
        result.put("token", jwtUtil.create(loginUser));
        result.put("user", profile(loginUser));
        result.put("openid", openid);
        if (nickName != null) {
            result.put("nickName", nickName);
        }
        return result;
    }

    public Map<String, Object> refresh(String token) {
        LoginUser cached;
        try {
            cached = jwtUtil.parse(token);
        } catch (Exception e) {
            throw new BizException(401, "登录已过期，请重新登录");
        }
        SysUser user = userMapper.selectById(cached.getId());
        if (user == null || !Objects.equals(user.getStatus(), 1)) {
            throw new BizException(401, "账号不可用");
        }
        LoginUser loginUser = buildLoginUser(user);
        Map<String, Object> result = new HashMap<>();
        result.put("token", jwtUtil.create(loginUser));
        result.put("user", profile(loginUser));
        return result;
    }

    public Map<String, Object> profile() {
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        return profile(buildLoginUser(user));
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException("新密码至少 6 位");
        }
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        String oldMd5 = DigestUtils.md5DigestAsHex(oldPassword.getBytes(StandardCharsets.UTF_8));
        if (!oldMd5.equalsIgnoreCase(user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setPassword(DigestUtils.md5DigestAsHex(newPassword.getBytes(StandardCharsets.UTF_8)));
        userMapper.updateById(update);
    }

    public LoginUser buildLoginUser(SysUser user) {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setRealName(user.getRealName());
        loginUser.setSchoolId(user.getSchoolId());
        if (user.getSchoolId() != null) {
            School school = schoolMapper.selectById(user.getSchoolId());
            if (school != null) {
                loginUser.setSchoolName(school.getSchoolName());
            }
        }

        List<SysUserRole> relations = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, user.getId()));
        List<Long> roleIds = relations.stream().map(SysUserRole::getRoleId).distinct().collect(Collectors.toList());
        List<SysRole> roles = roleIds.isEmpty() ? new ArrayList<>() : roleMapper.selectBatchIds(roleIds);
        loginUser.setRoleCodes(roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList()));
        int scope = roles.stream().map(SysRole::getDataScope).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).min().orElse(1);
        loginUser.setDataScope(scope);

        if (roleIds.isEmpty()) {
            loginUser.setPerms(new ArrayList<>());
            return loginUser;
        }
        List<SysRolePermission> rolePerms = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().in(SysRolePermission::getRoleId, roleIds));
        List<Long> permIds = rolePerms.stream().map(SysRolePermission::getPermissionId).distinct().collect(Collectors.toList());
        if (!permIds.isEmpty()) {
            List<SysPermission> permissions = permissionMapper.selectBatchIds(permIds);
            loginUser.setPerms(permissions.stream().map(SysPermission::getPermCode).distinct().collect(Collectors.toList()));
        }
        if (loginUser.getRoleCodes().contains("admin")) {
            loginUser.getPerms().add("*");
        }
        return loginUser;
    }

    private Map<String, Object> profile(LoginUser loginUser) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", loginUser.getId());
        map.put("username", loginUser.getUsername());
        map.put("realName", loginUser.getRealName());
        map.put("schoolId", loginUser.getSchoolId());
        map.put("schoolName", loginUser.getSchoolName());
        map.put("dataScope", loginUser.getDataScope());
        map.put("roles", loginUser.getRoleCodes());
        map.put("perms", loginUser.getPerms());
        SysUser user = userMapper.selectById(loginUser.getId());
        if (user != null) {
            map.put("avatar", user.getAvatar());
            map.put("phone", user.getPhone());
            map.put("lastLoginAt", user.getLastLoginAt());
        }
        return map;
    }

    private void writeLoginLog(String username, String ip, String device, int status, String message) {
        SysLoginLog log = new SysLoginLog();
        log.setUsername(username);
        log.setIp(ip);
        log.setDevice(device);
        log.setStatus(status);
        log.setMessage(message);
        loginLogMapper.insert(log);
    }
}
