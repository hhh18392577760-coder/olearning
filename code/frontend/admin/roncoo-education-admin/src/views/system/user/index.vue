<template>
  <div class="app-container user-page">
    <div class="page_head">
      <div class="search_bar clearfix">
        <el-form :model="query" inline label-width="80px">
          <el-form-item>
            <el-input v-model="query.keyword" placeholder="用户名/员工号/姓名/手机号" prefix-icon="Search" clearable @keyup.enter="handleQuery()" />
          </el-form-item>
          <el-form-item>
            <el-tree-select
              v-model="query.deptId"
              :data="deptOptions"
              :props="{ label: 'deptName', value: 'id', children: 'children' }"
              check-strictly
              clearable
              filterable
              placeholder="部门"
              style="width: 180px"
            />
          </el-form-item>
          <el-form-item>
            <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
              <el-option label="启用" value="ACTIVE" />
              <el-option label="停用" value="DISABLED" />
              <el-option label="锁定" value="LOCKED" />
              <el-option label="离职" value="RESIGNED" />
              <el-option label="待激活" value="PENDING" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuery()">查询</el-button>
            <el-button @click="resetQuery()">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="button_bar">
        <el-button v-permission="'sys:user:save'" type="primary" @click="openFormModal()">新增用户</el-button>
        <el-button v-permission="'sys:user:import'" @click="downloadTemplate()">下载模板</el-button>
        <el-button v-permission="'sys:user:import'" :loading="importing" @click="chooseImportFile()">导入</el-button>
        <el-button v-permission="'sys:user:export'" :loading="exporting" @click="exportUsers()">导出</el-button>
        <input ref="fileInputRef" type="file" accept=".xlsx" class="hidden-file" @change="handleImportFile" />
      </div>
    </div>

    <el-table v-loading="page.loading" :data="page.list" row-key="id" class="drag-table">
      <el-table-column label="用户名" min-width="130" prop="username" />
      <el-table-column label="员工号" min-width="120" prop="employeeNo" />
      <el-table-column label="姓名" min-width="110" prop="realName" />
      <el-table-column label="手机号" min-width="130" prop="mobile" />
      <el-table-column label="邮箱" min-width="170" prop="email" show-overflow-tooltip />
      <el-table-column label="部门" min-width="150" prop="deptName" show-overflow-tooltip />
      <el-table-column label="岗位ID" width="90" prop="postId" />
      <el-table-column label="职级ID" width="90" prop="gradeId" />
      <el-table-column label="角色" min-width="150">
        <template #default="scope">
          <el-tag v-for="(i, index) in scope.row.roleNameList" :key="index" style="margin: 4px">{{ i }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="scope">
          <el-tag :type="statusType(scope.row.status)">{{ statusText(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="150" prop="remark" show-overflow-tooltip />
      <el-table-column label="操作" width="310" fixed="right">
        <template #default="scope">
          <el-button v-permission="'sys:user:edit'" text type="primary" @click="openFormModal(scope.row)">编辑</el-button>
          <el-divider direction="vertical" />
          <el-button v-permission="'sys:user:role:grant'" text type="primary" @click="openRoleModal(scope.row)">角色</el-button>
          <el-divider direction="vertical" />
          <el-dropdown>
            <el-button text type="primary">
              更多
              <el-icon class="el-icon--right">
                <arrow-down />
              </el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item>
                  <el-button v-permission="'sys:user:resetPassword'" text type="primary" @click="openPasswordModal(scope.row)">重置密码</el-button>
                </el-dropdown-item>
                <el-dropdown-item>
                  <el-button v-permission="'sys:user:status'" text type="primary" @click="toggleStatus(scope.row)">
                    {{ scope.row.status === 'ACTIVE' ? '停用' : '启用' }}
                  </el-button>
                </el-dropdown-item>
                <el-dropdown-item>
                  <el-button v-permission="'sys:user:delete'" text type="primary" @click="handleDelete(scope.row)">删除</el-button>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-model:current-page="page.pageCurrent" v-model:page-size="page.pageSize" :total="page.totalCount" @pagination="handlePage" />
    <user-form ref="formRef" @refresh="handlePage" />
    <password ref="passwordRef" @refresh="handlePage" />
    <role-set v-if="roleVisible" ref="roleRef" @refresh="handleRole" />

    <el-dialog :model-value="importResultVisible" title="导入结果" width="760px" @close="importResultVisible = false">
      <div class="import-summary">
        <el-tag type="success">成功 {{ importResult.successCount || 0 }}</el-tag>
        <el-tag type="danger">失败 {{ importResult.failCount || 0 }}</el-tag>
        <el-tag>总行数 {{ importResult.totalCount || 0 }}</el-tag>
      </div>
      <el-table v-if="importResult.errors?.length" :data="importResult.errors" max-height="360">
        <el-table-column label="行号" width="80" prop="rowNo" />
        <el-table-column label="用户名" width="120" prop="username" />
        <el-table-column label="员工号" width="120" prop="employeeNo" />
        <el-table-column label="手机号" width="130" prop="mobile" />
        <el-table-column label="姓名" width="100" prop="realName" />
        <el-table-column label="错误原因" min-width="240" prop="errorMessage" show-overflow-tooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
  import { nextTick, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { systemApi } from '@/api/system'
  import Pagination from '@/components/Pagination/index.vue'
  import useTable from '@/utils/table'
  import UserForm from './UserForm.vue'
  import Password from './Password.vue'
  import RoleSet from './RoleSet.vue'

  const roleRef = ref()
  const roleVisible = ref(false)
  const formRef = ref()
  const passwordRef = ref()
  const fileInputRef = ref()
  const deptOptions = ref([])
  const importing = ref(false)
  const exporting = ref(false)
  const importResultVisible = ref(false)
  const importResult = reactive({
    totalCount: 0,
    successCount: 0,
    failCount: 0,
    errors: []
  })

  const { page, handlePage, query, handleQuery, resetQuery, handleDelete } = useTable({
    page: systemApi.sysUserPage,
    delete: systemApi.sysUserDelete,
    sort: systemApi.sysUserSort
  })

  const openRoleModal = (item) => {
    roleVisible.value = true
    nextTick(() => {
      roleRef.value.onOpen(item)
    })
  }

  const handleRole = () => {
    roleVisible.value = false
    handlePage()
  }

  const openPasswordModal = (item) => {
    passwordRef.value.onOpen(item)
  }

  const openFormModal = (item) => {
    formRef.value.onOpen(item, deptOptions.value)
  }

  const toggleStatus = async (row) => {
    const nextStatus = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
    await ElMessageBox.confirm(`确定${nextStatus === 'ACTIVE' ? '启用' : '停用'}该用户？`, '提示', {
      type: 'warning',
      cancelButtonText: '取消',
      confirmButtonText: '确定'
    })
    await systemApi.sysUserStatus({ id: row.id, status: nextStatus })
    ElMessage.success('操作成功')
    await handlePage()
  }

  const chooseImportFile = () => {
    fileInputRef.value.click()
  }

  const handleImportFile = async (event) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    importing.value = true
    try {
      const res = await systemApi.sysUserImport(file)
      Object.assign(importResult, {
        totalCount: res?.totalCount || 0,
        successCount: res?.successCount || 0,
        failCount: res?.failCount || 0,
        errors: res?.errors || []
      })
      importResultVisible.value = true
      if (res?.success) {
        ElMessage.success('导入成功')
        await handlePage()
      } else {
        ElMessage.warning('导入存在错误行，请检查结果')
      }
    } finally {
      importing.value = false
    }
  }

  const downloadTemplate = async () => {
    const response = await systemApi.sysUserImportTemplate()
    saveBlob(response, 'enterprise_user_import_template.xlsx')
  }

  const exportUsers = async () => {
    exporting.value = true
    try {
      const response = await systemApi.sysUserExport({ ...query })
      saveBlob(response, 'enterprise_users.xlsx')
    } finally {
      exporting.value = false
    }
  }

  const saveBlob = (response, fallbackName) => {
    const blob = response.data instanceof Blob ? response.data : new Blob([response.data])
    const filename = getFilename(response.headers?.['content-disposition']) || fallbackName
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = filename
    link.click()
    window.URL.revokeObjectURL(url)
  }

  const getFilename = (contentDisposition) => {
    if (!contentDisposition) return ''
    const utf8Match = contentDisposition.match(/filename\*=UTF-8''([^;]+)/i)
    if (utf8Match) return decodeURIComponent(utf8Match[1])
    const normalMatch = contentDisposition.match(/filename="?([^";]+)"?/i)
    return normalMatch ? normalMatch[1] : ''
  }

  const statusText = (status) => {
    const map = {
      ACTIVE: '启用',
      DISABLED: '停用',
      LOCKED: '锁定',
      RESIGNED: '离职',
      PENDING: '待激活'
    }
    return map[status] || status || '-'
  }

  const statusType = (status) => {
    const map = {
      ACTIVE: 'success',
      DISABLED: 'info',
      LOCKED: 'warning',
      RESIGNED: 'danger',
      PENDING: ''
    }
    return map[status] || ''
  }

  onMounted(async () => {
    deptOptions.value = await systemApi.sysDeptTree()
  })
</script>

<style scoped>
  .hidden-file {
    display: none;
  }

  .import-summary {
    display: flex;
    gap: 8px;
    margin-bottom: 12px;
  }
</style>
