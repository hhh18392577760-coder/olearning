package com.roncoo.education.system.service.admin.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

@Data
@Accessors(chain = true)
public class AdminSysDeptUpdateReq implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "部门ID", required = true)
    private Long id;

    @ApiModelProperty(value = "父部门ID，根部门为0")
    private Long parentId;

    @ApiModelProperty(value = "部门编码", required = true)
    private String deptCode;

    @ApiModelProperty(value = "部门名称", required = true)
    private String deptName;

    @ApiModelProperty(value = "部门负责人用户ID")
    private Long leaderUserId;

    @ApiModelProperty(value = "排序")
    private Integer sortNo;

    @ApiModelProperty(value = "状态：ACTIVE、DISABLED")
    private String status;

    @ApiModelProperty(value = "备注")
    private String remark;
}
