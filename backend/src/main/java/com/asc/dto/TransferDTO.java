package com.asc.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TransferDTO {

    @NotNull(message = "请选择学生")
    private Long studentId;

    @NotNull(message = "请选择目标班级")
    private Long classId;

    private String reason;
}
