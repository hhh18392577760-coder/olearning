package com.roncoo.education.system.service.admin.biz;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.roncoo.education.common.core.base.Result;
import com.roncoo.education.common.core.enums.ResultEnum;
import com.roncoo.education.common.tools.BeanUtil;
import com.roncoo.education.common.base.BaseBiz;
import com.roncoo.education.system.dao.SysMenuDao;
import com.roncoo.education.system.dao.impl.mapper.entity.SysMenu;
import com.roncoo.education.system.dao.impl.mapper.entity.SysMenuExample;
import com.roncoo.education.system.service.admin.req.*;
import com.roncoo.education.system.service.admin.resp.AdminSysMenuResp;
import com.roncoo.education.system.service.admin.resp.AdminSysMenuViewResp;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 菜单信息
 *
 * @author wujing
 */
@Component
@RequiredArgsConstructor
public class AdminSysMenuBiz extends BaseBiz {

    @NotNull
    private final SysMenuDao dao;

    public Result<List<AdminSysMenuResp>> list(AdminSysMenuListReq req) {
        SysMenuExample example = new SysMenuExample();
        SysMenuExample.Criteria c = example.createCriteria();
        if (StringUtils.hasText(req.getMenuName())) {
            c.andMenuNameEqualTo(req.getMenuName());
        }
        if (ObjectUtil.isNotEmpty(req.getStatusId())) {
            c.andStatusIdEqualTo(req.getStatusId());
        }
        example.setOrderByClause("sort asc, id desc");
        List<SysMenu> sysMenuList = dao.listByExample(example);
        if (StringUtils.hasText(req.getMenuCode())) {
            String menuCode = req.getMenuCode().trim().toUpperCase(Locale.ROOT);
            sysMenuList = sysMenuList.stream()
                    .filter(item -> menuCode.equals(item.getMenuCode()))
                    .collect(Collectors.toList());
        }
        if (StringUtils.hasText(req.getClientType())) {
            String clientType = req.getClientType().trim().toUpperCase(Locale.ROOT);
            sysMenuList = sysMenuList.stream()
                    .filter(item -> clientType.equals(item.getClientType()))
                    .collect(Collectors.toList());
        }
        if (StringUtils.hasText(req.getStatus())) {
            String status = req.getStatus().trim().toUpperCase(Locale.ROOT);
            sysMenuList = sysMenuList.stream()
                    .filter(item -> status.equals(item.getStatus()))
                    .collect(Collectors.toList());
        }
        return Result.success(filter(0L, sysMenuList));
    }

    /**
     * 菜单层级处理
     */
    private List<AdminSysMenuResp> filter(Long parentId, List<SysMenu> menuList) {
        List<SysMenu> sysMenuList = menuList.stream().filter(item -> parentId.compareTo(item.getParentId()) == 0).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(sysMenuList)) {
            List<AdminSysMenuResp> respList = BeanUtil.copyProperties(sysMenuList, AdminSysMenuResp.class);
            for (AdminSysMenuResp resp : respList) {
                resp.setChildrenList(filter(resp.getId(), menuList));
            }
            return respList;
        }
        return null;
    }

    public Result<String> save(AdminSysMenuSaveReq req) {
        if (!StringUtils.hasText(req.getMenuName())) {
            return Result.error("菜单名称不能为空");
        }
        if (!StringUtils.hasText(req.getMenuCode())) {
            return Result.error("菜单编码不能为空");
        }
        String menuCode = normalizeCode(req.getMenuCode());
        if (ObjectUtil.isNotNull(dao.getByMenuCode(menuCode))) {
            return Result.error("菜单编码已存在");
        }
        String clientType = defaultValue(req.getClientType(), "ADMIN");
        String status = defaultValue(req.getStatus(), "ACTIVE");
        if (!isValidClientType(clientType)) {
            return Result.error("客户端类型不正确");
        }
        if (!isValidStatus(status)) {
            return Result.error("菜单状态不正确");
        }
        SysMenu record = BeanUtil.copyProperties(req, SysMenu.class);
        record.setMenuCode(menuCode);
        record.setClientType(clientType);
        record.setRouteName(defaultValue(req.getRouteName(), menuCode));
        record.setStatus(status);
        record.setStatusId(toStatusId(status));
        record.setParentId(record.getParentId() == null ? 0L : record.getParentId());
        record.setMenuType(record.getMenuType() == null ? 1 : record.getMenuType());
        record.setIsShow(record.getIsShow() == null ? Boolean.TRUE : record.getIsShow());
        record.setSort(record.getSort() == null ? 1 : record.getSort());
        record.setGmtCreate(LocalDateTime.now());
        record.setGmtModified(LocalDateTime.now());
        int results = dao.save(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_SAVE_FAIL);
    }

    public Result<String> delete(AdminSysMenuDeleteReq req) {
        if (req.getId() == null) {
            return Result.error("主键ID不能为空");
        }
        // 存在子菜单则不允许删除
        List<SysMenu> list = dao.listByParentId(req.getId());
        if (CollectionUtil.isNotEmpty(list)) {
            return Result.error("请先删除下级菜单");
        }
        int results = dao.deleteById(req.getId());
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_DELETE_FAIL);
    }

    public Result<String> update(AdminSysMenuUpdateReq req) {
        if (req.getId() == null) {
            return Result.error("主键ID不能为空");
        }
        SysMenu sysMenu = dao.getById(req.getId());
        if (ObjectUtil.isNull(sysMenu)) {
            return Result.error("找不到菜单信息");
        }
        SysMenu record = BeanUtil.copyProperties(req, SysMenu.class);
        if (StringUtils.hasText(req.getMenuCode())) {
            String menuCode = normalizeCode(req.getMenuCode());
            SysMenu exists = dao.getByMenuCode(menuCode);
            if (ObjectUtil.isNotNull(exists) && !exists.getId().equals(req.getId())) {
                return Result.error("菜单编码已存在");
            }
            record.setMenuCode(menuCode);
        }
        if (StringUtils.hasText(req.getClientType())) {
            String clientType = req.getClientType().trim().toUpperCase(Locale.ROOT);
            if (!isValidClientType(clientType)) {
                return Result.error("客户端类型不正确");
            }
            record.setClientType(clientType);
        }
        if (StringUtils.hasText(req.getStatus())) {
            String status = req.getStatus().trim().toUpperCase(Locale.ROOT);
            if (!isValidStatus(status)) {
                return Result.error("菜单状态不正确");
            }
            record.setStatus(status);
            record.setStatusId(toStatusId(status));
        } else if (ObjectUtil.isNotNull(req.getStatusId())) {
            record.setStatus(req.getStatusId() == 1 ? "ACTIVE" : "DISABLED");
        }
        record.setGmtModified(LocalDateTime.now());
        int results = dao.updateById(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_UPDATE_FAIL);
    }

    public Result<AdminSysMenuViewResp> view(AdminSysMenuViewReq req) {
        if (req.getId() == null) {
            return Result.error("主键ID不能为空");
        }
        SysMenu record = dao.getById(req.getId());
        if (ObjectUtil.isNull(record)) {
            return Result.error("找不到菜单信息");
        }
        return Result.success(BeanUtil.copyProperties(record, AdminSysMenuViewResp.class));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String defaultValue(String value, String defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isValidClientType(String clientType) {
        return "ADMIN".equals(clientType) || "LEARNER".equals(clientType);
    }

    private boolean isValidStatus(String status) {
        return "ACTIVE".equals(status) || "DISABLED".equals(status);
    }

    private int toStatusId(String status) {
        return "ACTIVE".equals(status) ? 1 : 0;
    }
}
