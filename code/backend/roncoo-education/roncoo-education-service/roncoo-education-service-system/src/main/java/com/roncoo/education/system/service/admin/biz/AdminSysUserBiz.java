package com.roncoo.education.system.service.admin.biz;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.roncoo.education.common.base.BaseBiz;
import com.roncoo.education.common.base.ThreadContext;
import com.roncoo.education.common.base.page.Page;
import com.roncoo.education.common.base.page.PageUtil;
import com.roncoo.education.common.cache.CacheRedis;
import com.roncoo.education.common.core.base.Constants;
import com.roncoo.education.common.core.base.Result;
import com.roncoo.education.common.core.enums.ResultEnum;
import com.roncoo.education.common.tools.BeanUtil;
import com.roncoo.education.common.tools.Sha1Util;
import com.roncoo.education.system.dao.SysRoleDao;
import com.roncoo.education.system.dao.SysRoleUserDao;
import com.roncoo.education.system.dao.SysUserDao;
import com.roncoo.education.system.dao.impl.mapper.entity.SysMenu;
import com.roncoo.education.system.dao.impl.mapper.entity.SysRole;
import com.roncoo.education.system.dao.impl.mapper.entity.SysRoleUser;
import com.roncoo.education.system.dao.impl.mapper.entity.SysUser;
import com.roncoo.education.system.service.admin.req.AdminSysUserDeleteReq;
import com.roncoo.education.system.service.admin.req.AdminSysUserPageReq;
import com.roncoo.education.system.service.admin.req.AdminSysUserSaveReq;
import com.roncoo.education.system.service.admin.req.AdminSysUserStatusReq;
import com.roncoo.education.system.service.admin.req.AdminSysUserUpdatePasswordReq;
import com.roncoo.education.system.service.admin.req.AdminSysUserUpdateReq;
import com.roncoo.education.system.service.admin.req.AdminSysUserViewReq;
import com.roncoo.education.system.service.admin.resp.AdminSysMenuUserResp;
import com.roncoo.education.system.service.admin.resp.AdminSysUserImportErrorResp;
import com.roncoo.education.system.service.admin.resp.AdminSysUserImportResp;
import com.roncoo.education.system.service.admin.resp.AdminSysUserPageResp;
import com.roncoo.education.system.service.admin.resp.AdminSysUserViewResp;
import com.roncoo.education.system.service.biz.DataScope;
import com.roncoo.education.system.service.biz.DataScopeBiz;
import com.roncoo.education.system.service.biz.SysConfigCommonBiz;
import com.roncoo.education.system.service.biz.SysUserCommonBiz;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSysUserBiz extends BaseBiz {
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DISABLED = "DISABLED";
    private static final String STATUS_LOCKED = "LOCKED";
    private static final String STATUS_RESIGNED = "RESIGNED";
    private static final String STATUS_PENDING = "PENDING";
    private static final String USER_TYPE_EMPLOYEE = "EMPLOYEE";
    private static final String DEFAULT_IMPORT_PASSWORD = "Aa123456";
    private static final String[] IMPORT_HEADERS = new String[]{"用户名", "员工号", "手机号", "姓名", "邮箱", "部门ID", "岗位ID", "职级ID", "用户类型", "状态", "备注", "初始密码"};
    private static final String[] EXPORT_HEADERS = new String[]{"用户ID", "用户名", "员工号", "手机号", "姓名", "邮箱", "部门", "岗位", "职级", "用户类型", "状态", "首次登录", "最后登录时间", "创建时间", "备注"};
    private static final DateTimeFormatter EXPORT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @NotNull
    private final SysUserDao dao;
    @NotNull
    private final SysRoleUserDao sysRoleUserDao;
    @NotNull
    private final SysRoleDao sysRoleDao;
    @NotNull
    private final SysUserCommonBiz sysUserCommonBiz;
    @NotNull
    private final SysConfigCommonBiz sysConfigCommonBiz;
    @NotNull
    private final CacheRedis cacheRedis;
    @NotNull
    private final DataScopeBiz dataScopeBiz;

    public Result<Page<AdminSysUserPageResp>> listForPage(AdminSysUserPageReq req) {
        injectDataScope(req);
        Page<SysUser> page = dao.pageEnterprise(req);
        Page<AdminSysUserPageResp> respPage = PageUtil.transform(page, AdminSysUserPageResp.class);
        if (CollUtil.isNotEmpty(respPage.getList())) {
            List<Long> userIdList = respPage.getList().stream().map(AdminSysUserPageResp::getId).collect(Collectors.toList());
            List<SysRoleUser> roleUserList = sysRoleUserDao.listByUserIds(userIdList);
            if (CollUtil.isNotEmpty(roleUserList)) {
                List<Long> roles = roleUserList.stream().map(SysRoleUser::getRoleId).collect(Collectors.toList());
                List<SysRole> roleList = sysRoleDao.listByIds(roles);
                fillRoleNames(respPage, roleUserList, roleList);
            }
        }
        return Result.success(respPage);
    }

    private void fillRoleNames(Page<AdminSysUserPageResp> respPage, List<SysRoleUser> roleUserList, List<SysRole> roleList) {
        if (CollUtil.isEmpty(roleList)) {
            return;
        }
        Map<Long, String> roleNameMap = roleList.stream().collect(Collectors.toMap(SysRole::getId, SysRole::getRoleName));
        Map<Long, List<Long>> userRoleMap = roleUserList.stream().collect(Collectors.groupingBy(SysRoleUser::getUserId, Collectors.mapping(SysRoleUser::getRoleId, Collectors.toList())));
        for (AdminSysUserPageResp resp : respPage.getList()) {
            List<Long> roleIdList = userRoleMap.get(resp.getId());
            if (CollUtil.isEmpty(roleIdList)) {
                continue;
            }
            List<String> roleNameList = new ArrayList<>();
            for (Long roleId : roleIdList) {
                roleNameList.add(roleNameMap.get(roleId));
            }
            resp.setRoleNameList(roleNameList);
        }
    }

    public Result<String> save(AdminSysUserSaveReq req) {
        String mobilePsw = sysConfigCommonBiz.decrypt(req.getMobilePwdEncrypt());
        if (!StringUtils.hasText(mobilePsw)) {
            return Result.error("密码不能为空");
        }

        normalizeSaveReq(req);
        Result<String> validateResult = validateUserUnique(req.getMobile(), req.getUsername(), req.getEmployeeNo(), req.getEmail(), null);
        if (!ResultEnum.SUCCESS.getCode().equals(validateResult.getCode())) {
            return validateResult;
        }

        SysUser record = BeanUtil.copyProperties(req, SysUser.class);
        record.setMobileSalt(IdUtil.simpleUUID());
        String passwordHash = Sha1Util.getSign(record.getMobileSalt() + mobilePsw);
        record.setMobilePsw(passwordHash);
        record.setPasswordHash(passwordHash);
        record.setStatusId(toStatusId(record.getStatus()));
        record.setFirstLogin(1);
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        int results = dao.save(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_SAVE_FAIL);
    }

    @Transactional
    public Result<String> delete(AdminSysUserDeleteReq req) {
        if (req.getId() == null) {
            return Result.error("主键ID不能为空");
        }
        sysRoleUserDao.deleteByUserId(req.getId());
        dao.deleteById(req.getId());
        return Result.success("操作成功");
    }

    public Result<String> update(AdminSysUserUpdateReq req) {
        if (req.getId() == null) {
            return Result.error("主键ID不能为空");
        }
        SysUser sysUser = dao.getById(req.getId());
        if (ObjectUtil.isNull(sysUser)) {
            return Result.error("找不到管理员信息");
        }
        normalizeUpdateReq(req, sysUser);
        Result<String> validateResult = validateUserUnique(req.getMobile(), req.getUsername(), req.getEmployeeNo(), req.getEmail(), req.getId());
        if (!ResultEnum.SUCCESS.getCode().equals(validateResult.getCode())) {
            return validateResult;
        }

        SysUser record = BeanUtil.copyProperties(req, SysUser.class);
        record.setStatusId(req.getStatusId() == null ? toStatusId(record.getStatus()) : req.getStatusId());
        record.setUpdatedAt(LocalDateTime.now());
        int results = dao.updateById(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_UPDATE_FAIL);
    }

    public Result<String> updateStatus(AdminSysUserStatusReq req) {
        if (req.getId() == null) {
            return Result.error("用户ID不能为空");
        }
        if (!isValidStatus(req.getStatus())) {
            return Result.error("用户状态不合法");
        }
        SysUser sysUser = dao.getById(req.getId());
        if (ObjectUtil.isNull(sysUser)) {
            return Result.error("用户不存在");
        }
        SysUser record = new SysUser();
        record.setId(req.getId());
        record.setStatus(req.getStatus());
        record.setStatusId(toStatusId(req.getStatus()));
        record.setUpdatedAt(LocalDateTime.now());
        int results = dao.updateById(record);
        if (results > 0) {
            if (!STATUS_ACTIVE.equals(req.getStatus())) {
                cacheRedis.delete(Constants.RedisPre.ADMIN_APIS.concat(req.getId().toString()));
            }
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_UPDATE_FAIL);
    }

    public Result<AdminSysUserViewResp> view(AdminSysUserViewReq req) {
        if (req.getId() == null) {
            return Result.error("主键ID不能为空");
        }
        SysUser sysUser = dao.getById(req.getId());
        if (ObjectUtil.isNull(sysUser)) {
            return Result.error("管理员不存在");
        }
        AdminSysUserViewResp resp = BeanUtil.copyProperties(sysUser, AdminSysUserViewResp.class);
        resp.setUserId(sysUser.getId());
        resp.setAccount(sysUser.getMobile());
        resp.setAvatar("");
        resp.setClientType("ADMIN");
        resp.setDataScope("ALL");
        resp.setRoles(listRoleNames(sysUser.getId()));

        List<SysMenu> sysMenus = sysUserCommonBiz.listMenu(sysUser.getId());
        resp.setRouterList(sysUserCommonBiz.routerList(sysMenus));
        List<AdminSysMenuUserResp> menuList = sysUserCommonBiz.menuList(sysMenus);
        resp.setMenuList(menuList);
        resp.setMenus(menuList);

        List<String> permissions = sysMenus.stream().filter(item -> StringUtils.hasText(item.getPermission())).map(SysMenu::getPermission).collect(Collectors.toList());
        resp.setPermissionList(permissions);
        resp.setPermissions(permissions);

        List<String> apis = sysMenus.stream().filter(item -> StringUtils.hasText(item.getApis())).map(SysMenu::getApis).collect(Collectors.toList());
        cacheRedis.set(Constants.RedisPre.ADMIN_APIS.concat(sysUser.getId().toString()), apis, 1, TimeUnit.DAYS);
        return Result.success(resp);
    }

    private List<String> listRoleNames(Long userId) {
        List<SysRoleUser> roleUserList = sysRoleUserDao.listByUserId(userId);
        if (CollUtil.isEmpty(roleUserList)) {
            return new ArrayList<>();
        }
        List<SysRole> roleList = sysRoleDao.listByIds(roleUserList.stream().map(SysRoleUser::getRoleId).collect(Collectors.toList()));
        if (CollUtil.isEmpty(roleList)) {
            return new ArrayList<>();
        }
        return roleList.stream().map(SysRole::getRoleName).collect(Collectors.toList());
    }

    public void writeImportTemplate(HttpServletResponse response) {
        String filename = URLEncoder.encode("enterprise_user_import_template.xlsx", StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + filename);
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("用户导入模板");
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < IMPORT_HEADERS.length; i++) {
                headerRow.createCell(i).setCellValue(IMPORT_HEADERS[i]);
                sheet.setColumnWidth(i, 18 * 256);
            }
            Row exampleRow = sheet.createRow(1);
            exampleRow.createCell(0).setCellValue("zhangsan");
            exampleRow.createCell(1).setCellValue("E0001");
            exampleRow.createCell(2).setCellValue("13800000001");
            exampleRow.createCell(3).setCellValue("张三");
            exampleRow.createCell(4).setCellValue("zhangsan@example.com");
            exampleRow.createCell(5).setCellValue("1");
            exampleRow.createCell(6).setCellValue("1");
            exampleRow.createCell(7).setCellValue("1");
            exampleRow.createCell(8).setCellValue(USER_TYPE_EMPLOYEE);
            exampleRow.createCell(9).setCellValue(STATUS_ACTIVE);
            exampleRow.createCell(10).setCellValue("示例行，导入前请删除或替换");
            exampleRow.createCell(11).setCellValue(DEFAULT_IMPORT_PASSWORD);
            workbook.write(response.getOutputStream());
        } catch (IOException e) {
            log.error("write user import template failed", e);
            throw new IllegalStateException("用户导入模板生成失败");
        }
    }

    @Transactional
    public Result<AdminSysUserImportResp> importUsers(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("导入文件不能为空");
        }
        List<RowImportData> rows = new ArrayList<>();
        AdminSysUserImportResp resp = new AdminSysUserImportResp();
        try {
            readImportRows(file, rows, resp.getErrors());
        } catch (IOException e) {
            log.error("parse user import file failed", e);
            return Result.error("导入文件读取失败，请使用系统模板重新上传");
        }
        resp.setTotalCount(rows.size() + resp.getErrors().size());
        if (CollUtil.isEmpty(resp.getErrors())) {
            validateImportRows(rows, resp.getErrors());
        }
        if (CollUtil.isNotEmpty(resp.getErrors())) {
            resp.setFailCount(resp.getErrors().size());
            resp.setSuccess(false);
            return Result.success(resp);
        }

        for (RowImportData row : rows) {
            dao.save(toImportSysUser(row));
        }
        resp.setSuccessCount(rows.size());
        resp.setFailCount(0);
        resp.setSuccess(true);
        return Result.success(resp);
    }

    public void exportUsers(AdminSysUserPageReq req, HttpServletResponse response) {
        injectDataScope(req);
        List<SysUser> users = dao.listEnterprise(req);
        String filename = URLEncoder.encode("enterprise_users.xlsx", StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + filename);
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("企业用户");
            writeExportHeader(sheet);
            for (int i = 0; i < users.size(); i++) {
                writeExportRow(sheet.createRow(i + 1), users.get(i));
            }
            for (int i = 0; i < EXPORT_HEADERS.length; i++) {
                sheet.setColumnWidth(i, 18 * 256);
            }
            workbook.write(response.getOutputStream());
        } catch (IOException e) {
            log.error("export users failed", e);
            throw new IllegalStateException("用户导出失败");
        }
    }

    private void writeExportHeader(Sheet sheet) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < EXPORT_HEADERS.length; i++) {
            row.createCell(i).setCellValue(EXPORT_HEADERS[i]);
        }
    }

    private void writeExportRow(Row row, SysUser user) {
        row.createCell(0).setCellValue(toStringValue(user.getId()));
        row.createCell(1).setCellValue(toStringValue(user.getUsername()));
        row.createCell(2).setCellValue(toStringValue(user.getEmployeeNo()));
        row.createCell(3).setCellValue(toStringValue(user.getMobile()));
        row.createCell(4).setCellValue(toStringValue(user.getRealName()));
        row.createCell(5).setCellValue(toStringValue(user.getEmail()));
        row.createCell(6).setCellValue(toStringValue(user.getDeptName()));
        row.createCell(7).setCellValue(toStringValue(user.getPostName()));
        row.createCell(8).setCellValue(toStringValue(user.getGradeName()));
        row.createCell(9).setCellValue(toStringValue(user.getUserType()));
        row.createCell(10).setCellValue(toStringValue(user.getStatus()));
        row.createCell(11).setCellValue(user.getFirstLogin() != null && user.getFirstLogin() == 1 ? "是" : "否");
        row.createCell(12).setCellValue(formatTime(user.getLastLoginAt()));
        row.createCell(13).setCellValue(formatTime(user.getCreatedAt()));
        row.createCell(14).setCellValue(toStringValue(user.getRemark()));
    }

    private void readImportRows(MultipartFile file, List<RowImportData> rows, List<AdminSysUserImportErrorResp> errors) throws IOException {
        DataFormatter formatter = new DataFormatter();
        try (XSSFWorkbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            if (sheet == null || sheet.getPhysicalNumberOfRows() <= 1) {
                errors.add(new AdminSysUserImportErrorResp().setRowNo(1).setErrorMessage("导入文件没有可导入数据"));
                return;
            }
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isBlankRow(row, formatter)) {
                    continue;
                }
                rows.add(parseImportRow(row, formatter));
            }
            if (CollUtil.isEmpty(rows) && CollUtil.isEmpty(errors)) {
                errors.add(new AdminSysUserImportErrorResp().setRowNo(1).setErrorMessage("导入文件没有可导入数据"));
            }
        }
    }

    private RowImportData parseImportRow(Row row, DataFormatter formatter) {
        RowImportData data = new RowImportData();
        data.rowNo = row.getRowNum() + 1;
        data.username = getCellString(row, formatter, 0);
        data.employeeNo = getCellString(row, formatter, 1);
        data.mobile = getCellString(row, formatter, 2);
        data.realName = getCellString(row, formatter, 3);
        data.email = getCellString(row, formatter, 4);
        data.deptId = parseLong(getCellString(row, formatter, 5));
        data.postId = parseLong(getCellString(row, formatter, 6));
        data.gradeId = parseLong(getCellString(row, formatter, 7));
        data.userType = getCellString(row, formatter, 8);
        data.status = getCellString(row, formatter, 9);
        data.remark = getCellString(row, formatter, 10);
        data.password = getCellString(row, formatter, 11);
        return data;
    }

    private void validateImportRows(List<RowImportData> rows, List<AdminSysUserImportErrorResp> errors) {
        Set<String> mobiles = new HashSet<>();
        Set<String> usernames = new HashSet<>();
        Set<String> employeeNos = new HashSet<>();
        Set<String> emails = new HashSet<>();
        for (RowImportData row : rows) {
            normalizeImportRow(row);
            List<String> messages = new ArrayList<>();
            if (!StringUtils.hasText(row.mobile)) {
                messages.add("手机号不能为空");
            }
            if (!StringUtils.hasText(row.realName)) {
                messages.add("姓名不能为空");
            }
            if (!StringUtils.hasText(row.username)) {
                messages.add("用户名不能为空");
            }
            if (!StringUtils.hasText(row.employeeNo)) {
                messages.add("员工号不能为空");
            }
            if (!isValidStatus(row.status)) {
                messages.add("状态只能是 ACTIVE/DISABLED/LOCKED/RESIGNED/PENDING");
            }
            if (StringUtils.hasText(row.mobile) && !mobiles.add(row.mobile)) {
                messages.add("文件内手机号重复");
            }
            if (StringUtils.hasText(row.username) && !usernames.add(row.username)) {
                messages.add("文件内用户名重复");
            }
            if (StringUtils.hasText(row.employeeNo) && !employeeNos.add(row.employeeNo)) {
                messages.add("文件内员工号重复");
            }
            if (StringUtils.hasText(row.email) && !emails.add(row.email)) {
                messages.add("文件内邮箱重复");
            }
            Result<String> uniqueResult = validateUserUnique(row.mobile, row.username, row.employeeNo, row.email, null);
            if (!ResultEnum.SUCCESS.getCode().equals(uniqueResult.getCode())) {
                messages.add(uniqueResult.getMsg());
            }
            if (CollUtil.isNotEmpty(messages)) {
                errors.add(new AdminSysUserImportErrorResp()
                        .setRowNo(row.rowNo)
                        .setUsername(row.username)
                        .setEmployeeNo(row.employeeNo)
                        .setMobile(row.mobile)
                        .setRealName(row.realName)
                        .setErrorMessage(String.join("；", messages)));
            }
        }
    }

    private SysUser toImportSysUser(RowImportData row) {
        SysUser record = new SysUser();
        record.setUsername(row.username);
        record.setEmployeeNo(row.employeeNo);
        record.setMobile(row.mobile);
        record.setRealName(row.realName);
        record.setEmail(row.email);
        record.setDeptId(row.deptId);
        record.setPostId(row.postId);
        record.setGradeId(row.gradeId);
        record.setUserType(row.userType);
        record.setStatus(row.status);
        record.setStatusId(toStatusId(row.status));
        record.setRemark(row.remark);
        record.setFirstLogin(1);
        record.setMobileSalt(IdUtil.simpleUUID());
        String passwordHash = Sha1Util.getSign(record.getMobileSalt() + row.password);
        record.setMobilePsw(passwordHash);
        record.setPasswordHash(passwordHash);
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        return record;
    }

    private void normalizeImportRow(RowImportData row) {
        if (!StringUtils.hasText(row.username)) {
            row.username = row.mobile;
        }
        if (!StringUtils.hasText(row.employeeNo)) {
            row.employeeNo = row.mobile;
        }
        if (!StringUtils.hasText(row.userType)) {
            row.userType = USER_TYPE_EMPLOYEE;
        }
        if (!StringUtils.hasText(row.status)) {
            row.status = STATUS_ACTIVE;
        }
        if (!StringUtils.hasText(row.password)) {
            row.password = DEFAULT_IMPORT_PASSWORD;
        }
    }

    private boolean isBlankRow(Row row, DataFormatter formatter) {
        for (int i = 0; i < IMPORT_HEADERS.length; i++) {
            if (StringUtils.hasText(getCellString(row, formatter, i))) {
                return false;
            }
        }
        return true;
    }

    private String getCellString(Row row, DataFormatter formatter, int index) {
        Cell cell = row.getCell(index);
        return cell == null ? null : formatter.formatCellValue(cell).trim();
    }

    private Long parseLong(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "" : EXPORT_TIME_FORMATTER.format(time);
    }

    private String toStringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    public Result<String> updatePassword(AdminSysUserUpdatePasswordReq req) {
        String mobilePsw = sysConfigCommonBiz.decrypt(req.getMobilePwdEncrypt());
        if (!StringUtils.hasText(mobilePsw)) {
            return Result.error("密码不能为空");
        }
        if (req.getUserId() == null) {
            return Result.error("用户ID不能为空，请重试");
        }
        SysUser record = new SysUser();
        record.setId(req.getUserId());
        record.setMobileSalt(IdUtil.simpleUUID());
        String passwordHash = Sha1Util.getSign(record.getMobileSalt() + mobilePsw);
        record.setMobilePsw(passwordHash);
        record.setPasswordHash(passwordHash);
        record.setPasswordUpdatedAt(LocalDateTime.now());
        record.setFirstLogin(0);
        dao.updateById(record);
        return Result.success("操作成功");
    }

    private void normalizeSaveReq(AdminSysUserSaveReq req) {
        if (!StringUtils.hasText(req.getUsername())) {
            req.setUsername(req.getMobile());
        }
        if (!StringUtils.hasText(req.getEmployeeNo())) {
            req.setEmployeeNo(req.getMobile());
        }
        if (!StringUtils.hasText(req.getUserType())) {
            req.setUserType(USER_TYPE_EMPLOYEE);
        }
        if (!StringUtils.hasText(req.getStatus())) {
            req.setStatus(STATUS_ACTIVE);
        }
    }

    private void normalizeUpdateReq(AdminSysUserUpdateReq req, SysUser oldRecord) {
        if (!StringUtils.hasText(req.getUsername())) {
            req.setUsername(StringUtils.hasText(oldRecord.getUsername()) ? oldRecord.getUsername() : req.getMobile());
        }
        if (!StringUtils.hasText(req.getEmployeeNo())) {
            req.setEmployeeNo(StringUtils.hasText(oldRecord.getEmployeeNo()) ? oldRecord.getEmployeeNo() : req.getMobile());
        }
        if (!StringUtils.hasText(req.getUserType())) {
            req.setUserType(StringUtils.hasText(oldRecord.getUserType()) ? oldRecord.getUserType() : USER_TYPE_EMPLOYEE);
        }
        if (!StringUtils.hasText(req.getStatus())) {
            req.setStatus(StringUtils.hasText(oldRecord.getStatus()) ? oldRecord.getStatus() : fromStatusId(req.getStatusId()));
        }
    }

    private Result<String> validateUserUnique(String mobile, String username, String employeeNo, String email, Long excludeId) {
        if (!StringUtils.hasText(mobile)) {
            return Result.error("手机号不能为空");
        }
        if (!StringUtils.hasText(username)) {
            return Result.error("用户名不能为空");
        }
        if (!StringUtils.hasText(employeeNo)) {
            return Result.error("员工号不能为空");
        }
        if (dao.countByMobile(mobile, excludeId) > 0) {
            return Result.error("手机号已存在");
        }
        if (dao.countByUsername(username, excludeId) > 0) {
            return Result.error("用户名已存在");
        }
        if (dao.countByEmployeeNo(employeeNo, excludeId) > 0) {
            return Result.error("员工号已存在");
        }
        if (StringUtils.hasText(email) && dao.countByEmail(email, excludeId) > 0) {
            return Result.error("邮箱已存在");
        }
        return Result.success("ok");
    }

    private boolean isValidStatus(String status) {
        return STATUS_ACTIVE.equals(status) || STATUS_DISABLED.equals(status) || STATUS_LOCKED.equals(status) || STATUS_RESIGNED.equals(status) || STATUS_PENDING.equals(status);
    }

    private Integer toStatusId(String status) {
        return STATUS_ACTIVE.equals(status) ? 1 : 2;
    }

    private String fromStatusId(Integer statusId) {
        if (statusId == null || statusId == 1) {
            return STATUS_ACTIVE;
        }
        return STATUS_DISABLED;
    }

    private void injectDataScope(AdminSysUserPageReq req) {
        Long currentUserId = ThreadContext.userId();
        DataScope dataScope = dataScopeBiz.calculate(currentUserId);
        req.setCurrentUserId(currentUserId);
        req.setDataScopeType(dataScope.getScopeType());
        req.setDataScopeDeptIds(dataScope.getDeptIds());
    }

    private static class RowImportData {
        private Integer rowNo;
        private String username;
        private String employeeNo;
        private String mobile;
        private String realName;
        private String email;
        private Long deptId;
        private Long postId;
        private Long gradeId;
        private String userType;
        private String status;
        private String remark;
        private String password;
    }
}
