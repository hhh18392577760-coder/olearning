package com.roncoo.education.system.service.admin.resp;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 后台用户信息-查看
 *
 * @author wujing
 */
@Data
@Accessors(chain = true)
public class AdminSysUserViewResp implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ApiModelProperty(value = "主键")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @ApiModelProperty(value = "当前用户ID")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;
    /**
     * 状态(1:正常，0:禁用)
     */
    @ApiModelProperty(value = "状态(1:正常，0:禁用)")
    private Integer statusId;
    /**
     * 排序
     */
    @ApiModelProperty(value = "排序")
    private Integer sort;
    /**
     * 手机
     */
    @ApiModelProperty(value = "手机")
    private String mobile;

    @ApiModelProperty(value = "账号")
    private String account;
    /**
     * 真实姓名
     */
    @ApiModelProperty(value = "真实姓名")
    private String realName;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "头像")
    private String avatar;

    @ApiModelProperty(value = "客户端类型")
    private String clientType;

    @ApiModelProperty(value = "角色")
    private List<String> roles;

    @ApiModelProperty(value = "权限")
    private List<String> permissions;

    @ApiModelProperty(value = "菜单摘要")
    private List<AdminSysMenuUserResp> menus;

    @ApiModelProperty(value = "数据权限范围")
    private String dataScope;

    @ApiModelProperty(value = "用户路由", required = true)
    private List<AdminSysUserLoginRouterResp> routerList;

    @ApiModelProperty(value = "用户菜单", required = true)
    private List<AdminSysMenuUserResp> menuList;

    @ApiModelProperty(value = "前端权限", required = true)
    private List<String> permissionList;
}
