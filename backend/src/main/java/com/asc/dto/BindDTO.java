package com.asc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BindDTO {

    @NotBlank(message = "请输入学号")
    private String studentNo;

    @NotBlank(message = "请输入监护人手机号")
    private String guardianPhone;

    private String relation = "家长";
}
