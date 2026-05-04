package com.roncoo.education.system.service.admin.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 后台用户信息-分页
 *
 * @author wujing
 */
@Data
@Accessors(chain = true)
public class AdminSysUserPageReq implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * 手机
     */
    @ApiModelProperty(value = "手机", required = false)
    private String mobile;

    @ApiModelProperty(value = "关键词：用户名、员工号、姓名、手机号")
    private String keyword;

    @ApiModelProperty(value = "用户名")
    private String username;

    @ApiModelProperty(value = "员工号")
    private String employeeNo;

    @ApiModelProperty(value = "真实姓名")
    private String realName;

    @ApiModelProperty(value = "部门ID")
    private Long deptId;

    @ApiModelProperty(value = "岗位ID")
    private Long postId;

    @ApiModelProperty(value = "职级ID")
    private Long gradeId;

    @ApiModelProperty(value = "统一状态：ACTIVE、DISABLED、LOCKED、RESIGNED、PENDING")
    private String status;

    @ApiModelProperty(value = "旧状态：1正常，2禁用")
    private Integer statusId;

    @ApiModelProperty(value = "角色ID")
    private Long roleId;

    @ApiModelProperty(value = "数据权限类型：ALL、DEPT_SET、SELF")
    private String dataScopeType;

    @ApiModelProperty(value = "数据权限部门ID集合")
    private List<Long> dataScopeDeptIds;

    @ApiModelProperty(value = "当前登录用户ID")
    private Long currentUserId;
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
