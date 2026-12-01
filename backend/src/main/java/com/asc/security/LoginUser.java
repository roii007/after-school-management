package com.asc.security;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class LoginUser {

    private Long id;
    private String username;
    private String realName;
    private Long schoolId;
    private String schoolName;
    /** 1 全部 2 本校 3 本人任教班级 4 本人孩子 */
    private Integer dataScope = 1;
    private List<String> roleCodes = new ArrayList<>();
    private List<String> perms = new ArrayList<>();
}
