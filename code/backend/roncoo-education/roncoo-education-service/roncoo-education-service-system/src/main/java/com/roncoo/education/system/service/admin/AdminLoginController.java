package com.roncoo.education.system.service.admin;

import com.roncoo.education.common.auth.AuthTokenPair;
import com.roncoo.education.common.auth.LogoutTokenReq;
import com.roncoo.education.common.auth.RefreshTokenReq;
import com.roncoo.education.common.core.base.Result;
import com.roncoo.education.system.service.admin.biz.AdminLoginBiz;
import com.roncoo.education.system.service.admin.req.AdminSysUserLoginReq;
import com.roncoo.education.system.service.admin.resp.AdminSysUserLoginResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * @author fengyw
 */
@Api(tags = "admin-登录接口")
@RestController
@RequiredArgsConstructor
@RequestMapping("/system/admin/login")
public class AdminLoginController {

    private final AdminLoginBiz biz;

    @ApiOperation(value = "密码登录", notes = "用户使用密码登录")
    @PostMapping(value = "/password")
    public Result<AdminSysUserLoginResp> login(@RequestBody @Valid AdminSysUserLoginReq req) {
        return biz.login(req);
    }

    @ApiOperation(value = "刷新Token", notes = "使用refreshToken换取新的accessToken和refreshToken")
    @PostMapping(value = "/refresh-token")
    public Result<AuthTokenPair> refreshToken(@RequestBody @Valid RefreshTokenReq req) {
        return biz.refreshToken(req.getRefreshToken());
    }

    @ApiOperation(value = "退出登录", notes = "退出登录并使accessToken和refreshToken失效")
    @PostMapping(value = "/logout")
    public Result<String> logout(@RequestBody LogoutTokenReq req) {
        return biz.logout(req.getAccessToken(), req.getRefreshToken());
    }

}
