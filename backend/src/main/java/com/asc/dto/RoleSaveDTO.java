package com.asc.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class RoleSaveDTO {

    private Long id;

    @NotBlank(message = "请输入角色名称")
    private String roleName;

    @NotBlank(message = "请输入角色编码")
    private String roleCode;

    private String description;

    /** 1 全部 2 本校 3 本人任教班级 4 本人孩子 */
    private Integer dataScope = 1;

    private Integer status = 1;

    private List<Long> permissionIds = new ArrayList<>();
}
