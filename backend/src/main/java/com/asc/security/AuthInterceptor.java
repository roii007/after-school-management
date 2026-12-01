package com.asc.security;

import com.asc.common.BizException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || header.isBlank()) {
            throw new BizException(401, "未登录或登录已失效");
        }
        String token = header.startsWith("Bearer ") ? header.substring(7) : header;
        LoginUser user;
        try {
            user = jwtUtil.parse(token);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BizException(401, "登录已过期，请重新登录");
        }
        UserContext.set(user);

        RequirePerm perm = handlerMethod.getMethodAnnotation(RequirePerm.class);
        if (perm == null) {
            perm = handlerMethod.getBeanType().getAnnotation(RequirePerm.class);
        }
        if (perm != null && !user.getPerms().contains("*")) {
            boolean pass = false;
            for (String code : perm.value()) {
                if (user.getPerms().contains(code)) {
                    pass = true;
                    break;
                }
            }
            if (!pass) {
                throw new BizException(403, "无权访问该功能");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
