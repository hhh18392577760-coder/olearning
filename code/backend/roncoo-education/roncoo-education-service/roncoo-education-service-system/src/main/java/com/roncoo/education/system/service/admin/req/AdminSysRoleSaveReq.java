package com.roncoo.education.system.service.admin.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 角色信息-添加
 *
 * @author wujing
 */
@Data
@Accessors(chain = true)
public class AdminSysRoleSaveReq implements Serializable {

    private static final long serialVersionUID = 1L;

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

    @ApiModelProperty(value = "状态：ACTIVE、DISABLED")
    private String status;

    @ApiModelProperty(value = "排序")
    private Integer sort;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注", required = false)
    private String remark;
}
