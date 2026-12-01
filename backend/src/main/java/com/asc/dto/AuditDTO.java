package com.asc.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AuditDTO {

    /** 1 通过 2 驳回 */
    @NotNull(message = "请选择审核结果")
    private Integer result;

    private String remark;

    /** A / B / C，仅通过时有效 */
    private String level;

    private Integer score;
}
