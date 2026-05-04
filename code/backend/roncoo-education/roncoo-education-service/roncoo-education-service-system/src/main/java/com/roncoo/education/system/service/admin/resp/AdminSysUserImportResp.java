package com.roncoo.education.system.service.admin.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Accessors(chain = true)
public class AdminSysUserImportResp implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("读取总行数")
    private Integer totalCount = 0;

    @ApiModelProperty("成功导入行数")
    private Integer successCount = 0;

    @ApiModelProperty("失败行数")
    private Integer failCount = 0;

    @ApiModelProperty("是否全部导入成功")
    private Boolean success = false;

    @ApiModelProperty("错误行")
    private List<AdminSysUserImportErrorResp> errors = new ArrayList<>();
}
