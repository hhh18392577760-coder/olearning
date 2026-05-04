package com.roncoo.education.system.service.admin.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 后台用户信息-添加
 *
 * @author wujing
 */
@Data
@Accessors(chain = true)
public class AdminSysUserSaveReq implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * 手机
     */
    @ApiModelProperty(value = "手机", required = true)
    private String mobile;

    @ApiModelProperty(value = "用户名，不传时默认使用手机号")
    private String username;

    @ApiModelProperty(value = "员工号，不传时默认使用手机号")
    private String employeeNo;

    @ApiModelProperty(value = "邮箱")
    private String email;

    @ApiModelProperty(value = "部门ID")
    private Long deptId;

    @ApiModelProperty(value = "岗位ID")
    private Long postId;

    @ApiModelProperty(value = "职级ID")
    private Long gradeId;

    @ApiModelProperty(value = "用户类型：EMPLOYEE、EXTERNAL_LECTURER等")
    private String userType;

    @ApiModelProperty(value = "统一状态：ACTIVE、DISABLED、LOCKED、RESIGNED、PENDING")
    private String status;
    /**
     * 登录密码
     */
    @ApiModelProperty(value = "密码", required = true)
    private String mobilePwdEncrypt;
    /**
     * 真实姓名
     */
    @ApiModelProperty(value = "真实姓名", required = true)
    private String realName;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注", required = false)
    private String remark;

}
