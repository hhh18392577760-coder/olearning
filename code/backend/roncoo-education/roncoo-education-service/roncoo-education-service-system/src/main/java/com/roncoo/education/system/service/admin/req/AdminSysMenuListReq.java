package com.roncoo.education.system.service.admin.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 菜单信息-列出
 *
 * @author wujing
 */
@Data
@Accessors(chain = true)
public class AdminSysMenuListReq implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "菜单名称", required = false)
    private String menuName;

    @ApiModelProperty(value = "状态", required = false)
    private Integer statusId;

    @ApiModelProperty(value = "菜单编码", required = false)
    private String menuCode;

    @ApiModelProperty(value = "客户端类型", required = false)
    private String clientType;

    @ApiModelProperty(value = "业务状态", required = false)
    private String status;

}
