package com.roncoo.education.system.service.admin.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

@Data
@Accessors(chain = true)
public class AdminSysUserImportErrorResp implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("行号")
    private Integer rowNo;

    @ApiModelProperty("用户名")
    private String username;

    @ApiModelProperty("员工号")
    private String employeeNo;

    @ApiModelProperty("手机号")
    private String mobile;

    @ApiModelProperty("姓名")
    private String realName;

    @ApiModelProperty("错误原因")
    private String errorMessage;
}
