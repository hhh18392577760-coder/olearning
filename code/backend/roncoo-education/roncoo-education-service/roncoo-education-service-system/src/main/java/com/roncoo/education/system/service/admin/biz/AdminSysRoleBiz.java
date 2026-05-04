package com.roncoo.education.system.service.admin.biz;

import cn.hutool.core.util.ObjectUtil;
import com.roncoo.education.common.base.ThreadContext;
import com.roncoo.education.common.base.page.Page;
import com.roncoo.education.common.base.page.PageUtil;
import com.roncoo.education.common.core.base.Result;
import com.roncoo.education.common.core.enums.ResultEnum;
import com.roncoo.education.common.base.BaseBiz;
import com.roncoo.education.common.tools.BeanUtil;
import com.roncoo.education.system.dao.SysMenuRoleDao;
import com.roncoo.education.system.dao.SysRoleDao;
import com.roncoo.education.system.dao.impl.mapper.entity.SysRole;
import com.roncoo.education.system.dao.impl.mapper.entity.SysRoleExample;
import com.roncoo.education.system.dao.impl.mapper.entity.SysRoleExample.Criteria;
import com.roncoo.education.system.service.admin.req.*;
import com.roncoo.education.system.service.admin.resp.AdminSysRolePageResp;
import com.roncoo.education.system.service.admin.resp.AdminSysRoleViewResp;
import com.roncoo.education.system.service.biz.DataScope;
import com.roncoo.education.system.service.biz.DataScopeBiz;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 角色信息
 *
 * @author wujing
 */
@Component
@RequiredArgsConstructor
public class AdminSysRoleBiz extends BaseBiz {

    @NotNull
    private final SysRoleDao dao;

    @NotNull
    private final SysMenuRoleDao sysMenuRoleDao;

    @NotNull
    private final DataScopeBiz dataScopeBiz;

    public Result<Page<AdminSysRolePageResp>> listForPage(AdminSysRolePageReq req) {
        SysRoleExample example = new SysRoleExample();
        Criteria c = example.createCriteria();
        List<Long> visibleRoleIds = visibleRoleIds();
        if (visibleRoleIds != null && visibleRoleIds.isEmpty()) {
            return Result.success(new Page<>(0, 0, req.getPageCurrent(), req.getPageSize(), Collections.emptyList()));
        }
        if (visibleRoleIds != null) {
            c.andIdIn(visibleRoleIds);
        }
        if (StringUtils.hasText(req.getRoleName())) {
            c.andRoleNameLike("%" + req.getRoleName().trim() + "%");
        }
        if (req.getStatusId() != null) {
            c.andStatusIdEqualTo(req.getStatusId());
        }
        example.setOrderByClause(" sort asc, id desc ");
        Page<SysRole> page = dao.page(req.getPageCurrent(), req.getPageSize(), example);
        return Result.success(PageUtil.transform(page, AdminSysRolePageResp.class));
    }

    public Result<String> save(AdminSysRoleSaveReq req) {
        if (!StringUtils.hasText(req.getRoleName())) {
            return Result.error("角色名称不能为空");
        }
        String roleCode = normalizeCode(req.getRoleCode());
        if (!StringUtils.hasText(roleCode)) {
            return Result.error("角色编码不能为空");
        }
        SysRole exists = dao.getByRoleCode(roleCode);
        if (exists != null) {
            return Result.error("角色编码已存在");
        }
        if (!isValidDataScope(req.getDataScope())) {
            return Result.error("数据范围不合法");
        }
        if (!isValidStatus(req.getStatus())) {
            return Result.error("角色状态不合法");
        }
        SysRole record = BeanUtil.copyProperties(req, SysRole.class);
        record.setRoleCode(roleCode);
        record.setRoleType(defaultValue(normalizeCode(req.getRoleType()), "CUSTOM"));
        record.setDataScope(defaultValue(req.getDataScope(), "ALL"));
        record.setIncludeChildren(req.getIncludeChildren() == null || req.getIncludeChildren());
        record.setIsSystem(false);
        record.setStatus(defaultValue(req.getStatus(), "ACTIVE"));
        record.setStatusId(toStatusId(record.getStatus()));
        record.setSort(req.getSort() == null ? 1 : req.getSort());
        record.setGmtCreate(LocalDateTime.now());
        record.setGmtModified(LocalDateTime.now());
        int results = dao.save(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_SAVE_FAIL);
    }

    @Transactional(rollbackFor = Exception.class)
    public Result<String> delete(AdminSysRoleDeleteReq req) {
        if (ObjectUtil.isEmpty(req.getId())) {
            return Result.error("角色ID不能为空");
        }
        SysRole role = dao.getById(req.getId());
        if (role == null) {
            return Result.error("找不到角色信息");
        }
        if (Boolean.TRUE.equals(role.getIsSystem())) {
            return Result.error("系统内置角色不允许删除");
        }
        // 1、删除角色下的菜单
        sysMenuRoleDao.deleteByRoleId(req.getId());
        // 2、删除角色
        int results = dao.deleteById(req.getId());
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_DELETE_FAIL);
    }

    public Result<String> update(AdminSysRoleUpdateReq req) {
        if (req.getId() == null) {
            return Result.error("角色ID不能为空");
        }
        SysRole exists = dao.getById(req.getId());
        if (exists == null) {
            return Result.error("找不到角色信息");
        }
        String roleCode = normalizeCode(req.getRoleCode());
        if (StringUtils.hasText(roleCode)) {
            SysRole codeRole = dao.getByRoleCode(roleCode);
            if (codeRole != null && !codeRole.getId().equals(req.getId())) {
                return Result.error("角色编码已存在");
            }
        }
        if (!isValidDataScope(req.getDataScope())) {
            return Result.error("数据范围不合法");
        }
        if (!isValidStatus(req.getStatus())) {
            return Result.error("角色状态不合法");
        }
        SysRole record = BeanUtil.copyProperties(req, SysRole.class);
        record.setRoleCode(StringUtils.hasText(roleCode) ? roleCode : null);
        if (StringUtils.hasText(req.getRoleType())) {
            record.setRoleType(normalizeCode(req.getRoleType()));
        }
        if (StringUtils.hasText(req.getStatus())) {
            record.setStatus(req.getStatus());
            record.setStatusId(toStatusId(req.getStatus()));
        }
        record.setGmtModified(LocalDateTime.now());
        int results = dao.updateById(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_UPDATE_FAIL);
    }

    public Result<AdminSysRoleViewResp> view(AdminSysRoleViewReq req) {
        if (req.getId() == null) {
            return Result.error("角色ID不能为空");
        }
        SysRole record = dao.getById(req.getId());
        if (ObjectUtil.isNull(record)) {
            return Result.error("找不到角色信息");
        }
        return Result.success(BeanUtil.copyProperties(record, AdminSysRoleViewResp.class));
    }

    public Result<String> updateStatus(AdminSysRoleStatusReq req) {
        if (req.getId() == null) {
            return Result.error("角色ID不能为空");
        }
        if (!isValidStatus(req.getStatus())) {
            return Result.error("角色状态不合法");
        }
        SysRole role = dao.getById(req.getId());
        if (role == null) {
            return Result.error("找不到角色信息");
        }
        SysRole record = new SysRole();
        record.setId(req.getId());
        record.setStatus(req.getStatus());
        record.setStatusId(toStatusId(req.getStatus()));
        record.setGmtModified(LocalDateTime.now());
        int results = dao.updateById(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_UPDATE_FAIL);
    }

    private static String normalizeCode(String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static String defaultValue(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private static boolean isValidStatus(String status) {
        return !StringUtils.hasText(status) || "ACTIVE".equals(status) || "DISABLED".equals(status);
    }

    private static boolean isValidDataScope(String dataScope) {
        return !StringUtils.hasText(dataScope)
                || "ALL".equals(dataScope)
                || "DEPT".equals(dataScope)
                || "DEPT_AND_CHILD".equals(dataScope)
                || "SELF".equals(dataScope)
                || "CUSTOM".equals(dataScope);
    }

    private static Integer toStatusId(String status) {
        return "ACTIVE".equals(status) ? 1 : 2;
    }

    private List<Long> visibleRoleIds() {
        Long currentUserId = ThreadContext.userId();
        DataScope scope = dataScopeBiz.calculate(currentUserId);
        if (scope.isAll()) {
            return null;
        }
        return dataScopeBiz.listCurrentRoleIds(currentUserId);
    }
}
