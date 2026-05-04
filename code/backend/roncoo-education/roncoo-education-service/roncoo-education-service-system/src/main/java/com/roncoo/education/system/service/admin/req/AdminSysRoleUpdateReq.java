package com.roncoo.education.system.service.admin.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 角色信息-修改
 *
 * @author wujing
 */
@Data
@Accessors(chain = true)
public class AdminSysRoleUpdateReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ApiModelProperty(value = "主键", required = true)
    private Long id;
    /**
     * 状态(1:正常，0:禁用)
     */
    @ApiModelProperty(value = "状态(1:正常，0:禁用)", required = false)
    private Integer statusId;
    /**
     * 排序
     */
    @ApiModelProperty(value = "排序", required = false)
    private Integer sort;
    /**
     * 名称
     */
    @ApiModelProperty(value = "名称", required = true)
    private String roleName;

    @ApiModelProperty(value = "角色编码")
    private String roleCode;

    @ApiModelProperty(value = "角色类型：SYSTEM_ADMIN、TRAINING_ADMIN、LECTURER、LEARNER、AUDITOR、PROCTOR")
    private String roleType;

    @ApiModelProperty(value = "数据范围：ALL、DEPT、DEPT_AND_CHILD、SELF、CUSTOM")
    private String dataScope;

    @ApiModelProperty(value = "是否包含下级部门")
    private Boolean includeChildren;

    @ApiModelProperty(value = "是否系统内置角色")
    private Boolean isSystem;

    @ApiModelProperty(value = "状态：ACTIVE、DISABLED")
    private String status;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注", required = false)
    private String remark;
}
