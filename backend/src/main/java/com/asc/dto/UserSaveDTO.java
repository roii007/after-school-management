package com.asc.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class UserSaveDTO {

    private Long id;

    @NotBlank(message = "请输入登录账号")
    private String username;

    /** 新增时必填，编辑时留空表示不修改 */
    private String password;

    @NotBlank(message = "请输入姓名")
    private String realName;

    private String phone;

    private String avatar;

    private Long schoolId;

    private Integer status = 1;

    private List<Long> roleIds = new ArrayList<>();
}
