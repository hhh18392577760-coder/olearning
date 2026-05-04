package com.roncoo.education.system.service.admin;

import com.roncoo.education.common.base.SortReq;
import com.roncoo.education.common.core.base.Result;
import com.roncoo.education.common.log.SysLog;
import com.roncoo.education.common.log.SysLogCache;
import com.roncoo.education.system.service.admin.biz.AdminSysDeptBiz;
import com.roncoo.education.system.service.admin.req.AdminSysDeptSaveReq;
import com.roncoo.education.system.service.admin.req.AdminSysDeptStatusReq;
import com.roncoo.education.system.service.admin.req.AdminSysDeptUpdateReq;
import com.roncoo.education.system.service.admin.req.AdminSysDeptViewReq;
import com.roncoo.education.system.service.admin.resp.AdminSysDeptResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Api(tags = "admin-部门接口")
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/system/admin/sys/dept")
public class AdminSysDeptController {
    @NotNull
    private final AdminSysDeptBiz biz;

    @ApiOperation(value = "部门树", notes = "部门树接口")
    @SysLogCache
    @GetMapping(value = "/tree")
    public Result<List<AdminSysDeptResp>> tree() {
        return biz.tree();
    }

    @ApiOperation(value = "部门查看", notes = "部门查看接口")
    @SysLogCache
    @PostMapping(value = "/view")
    public Result<AdminSysDeptResp> view(@RequestBody AdminSysDeptViewReq req) {
        return biz.view(req);
    }

    @ApiOperation(value = "部门添加", notes = "部门添加接口")
    @SysLog(value = "部门添加")
    @PostMapping(value = "/save")
    public Result<String> save(@RequestBody AdminSysDeptSaveReq req) {
        return biz.save(req);
    }

    @ApiOperation(value = "部门修改", notes = "部门修改接口")
    @SysLog(value = "部门修改")
    @PutMapping(value = "/edit")
    public Result<String> update(@RequestBody AdminSysDeptUpdateReq req) {
        return biz.update(req);
    }

    @ApiOperation(value = "部门启停", notes = "部门启停接口")
    @SysLog(value = "部门启停")
    @PutMapping(value = "/status")
    public Result<String> status(@RequestBody AdminSysDeptStatusReq req) {
        return biz.updateStatus(req);
    }

    @ApiOperation(value = "部门排序", notes = "部门排序接口")
    @SysLog(value = "部门排序")
    @PutMapping(value = "/sort")
    public Result<Integer> sort(@RequestBody List<SortReq> req) {
        return biz.sort(req);
    }
}
