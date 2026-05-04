package com.roncoo.education.system.service.admin.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 角色信息-分页列出
 *
 * @author wujing
 */
@Data
@Accessors(chain = true)
public class AdminSysRolePageReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 状态(1:正常，0:禁用)
     */
    @ApiModelProperty(value = "状态(1:正常，0:禁用)", required = false)
    private Integer statusId;
    /**
     * 名称
     */
    @ApiModelProperty(value = "名称", required = false)
    private String roleName;

    @ApiModelProperty(value = "角色编码")
    private String roleCode;

    @ApiModelProperty(value = "角色类型")
    private String roleType;

    @ApiModelProperty(value = "统一状态：ACTIVE、DISABLED")
    private String status;

    /**
     * 当前页
     */
    @ApiModelProperty(value = "当前页", required = true)
    private int pageCurrent = 1;
    /**
     * 每页记录数
     */
    @ApiModelProperty(value = "每页记录数", required = true)
    private int pageSize = 20;
}
