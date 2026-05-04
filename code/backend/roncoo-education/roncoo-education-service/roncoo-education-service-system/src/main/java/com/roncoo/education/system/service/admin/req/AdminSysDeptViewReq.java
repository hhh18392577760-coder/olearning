package com.roncoo.education.system.service.admin.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

@Data
@Accessors(chain = true)
public class AdminSysDeptViewReq implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "部门ID", required = true)
    private Long id;
}
