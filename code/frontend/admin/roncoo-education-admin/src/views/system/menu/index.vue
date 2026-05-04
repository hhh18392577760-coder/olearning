<template>
  <div class="app-container">
    <div class="page_head">
      <div class="search_bar clearfix">
        <el-form :model="query" inline label-width="80px">
          <el-form-item>
            <el-input v-model="query.menuName" placeholder="请输入菜单名称" prefix-icon="Search" clearable />
          </el-form-item>
          <el-form-item>
            <el-input v-model="query.menuCode" placeholder="请输入菜单编码" prefix-icon="Search" clearable />
          </el-form-item>
          <el-form-item>
            <el-select v-model="query.clientType" placeholder="客户端" clearable>
              <el-option label="管理端" value="ADMIN" />
              <el-option label="学员端" value="LEARNER" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="query.status" placeholder="状态" clearable>
              <el-option label="启用" value="ACTIVE" />
              <el-option label="禁用" value="DISABLED" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handlePage()">查询</el-button>
            <el-button @click="resetQuery()">刷新</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="button_bar">
        <el-button v-permission="'sys:menu:save'" type="primary" @click="openFormModal(null, '0')">添加菜单</el-button>
      </div>
    </div>
    <el-table v-loading="page.loading" :data="page.list" :tree-props="{ children: 'childrenList', hasChildren: 'hasChildren' }" row-key="id">
      <el-table-column label="名称" min-width="180" prop="menuName">
        <template #default="scope">
          <span v-if="scope.row.menuIcon"><icon :name="scope.row.menuIcon" class="menu-icon" /> </span>
          {{ scope.row.menuName }}
          <div class="muted-code">{{ scope.row.menuCode }}</div>
        </template>
      </el-table-column>
      <el-table-column label="客户端" width="90">
        <template #default="scope">
          <el-tag :type="scope.row.clientType === 'LEARNER' ? 'success' : 'primary'">{{ scope.row.clientType === 'LEARNER' ? '学员端' : '管理端' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="90">
        <template #default="scope">
          <el-tag v-if="scope.row.menuType === 2 && !scope.row.isShow">路由</el-tag>
          <enum-view v-else :enum-name="'MenuTypeEnum'" :enum-value="scope.row.menuType" />
        </template>
      </el-table-column>
      <el-table-column label="路径/组件" min-width="180">
        <template #default="scope">
          <el-tag v-if="scope.row.path">{{ scope.row.path }}</el-tag>
          <br />
          <span>{{ scope.row.component }}</span>
          <div class="muted-code">{{ scope.row.routeName }}</div>
        </template>
      </el-table-column>
      <el-table-column label="前端权限/后端接口" min-width="220">
        <template #default="scope">
          <el-tag v-if="scope.row.permission">{{ scope.row.permission }}</el-tag>
          <br />
          <span>{{ scope.row.apis }}</span>
        </template>
      </el-table-column>
      <el-table-column label="排序" width="70" prop="sort" />
      <el-table-column label="状态" width="80">
        <template #default="scope">
          <el-tag :type="isActive(scope.row) ? 'success' : 'info'">{{ isActive(scope.row) ? '启用' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280">
        <template #default="scope">
          <el-button v-if="scope.row.menuType !== 3" v-permission="'sys:menu:save'" text type="primary" @click="openFormModal(null, scope.row.id)">新增</el-button>
          <el-divider direction="vertical" />
          <el-button v-permission="'sys:menu:edit'" text type="primary" @click="openFormModal(scope.row)">编辑</el-button>
          <el-divider direction="vertical" />
          <el-dropdown>
            <el-button text type="primary">
              更多操作
              <el-icon class="el-icon--right">
                <arrow-down />
              </el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item>
                  <el-button v-permission="'sys:menu:status'" text type="primary" @click="handleStatus(scope.row)">{{ isActive(scope.row) ? '禁用' : '启用' }}</el-button>
                </el-dropdown-item>
                <el-dropdown-item>
                  <el-button v-permission="'sys:menu:delete'" text type="primary" @click="handleDelete(scope.row)">删除</el-button>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>
    <menu-form ref="formRef" @refresh="handlePage" />
  </div>
</template>

<script setup>
  import { ElMessage } from 'element-plus'
  import useTable from '@/utils/table'
  import { ref } from 'vue'
  import MenuForm from './MenuForm.vue'
  import { systemApi } from '@/api/system'
  import EnumView from '@/components/Enum/View/index.vue'

  const formRef = ref()
  const openFormModal = (item, parentId) => {
    formRef.value.onOpen(item, parentId)
  }

  const { page, handlePage, query, resetQuery, handleDelete } = useTable({
    page: systemApi.sysMenuList,
    delete: systemApi.sysMenuDelete
  })

  const isActive = (row) => row.status === 'ACTIVE' || row.statusId === 1
  const handleStatus = async (row) => {
    const nextStatus = isActive(row) ? 'DISABLED' : 'ACTIVE'
    await systemApi.sysMenuEdit({
      id: row.id,
      status: nextStatus,
      statusId: nextStatus === 'ACTIVE' ? 1 : 0
    })
    ElMessage.success(nextStatus === 'ACTIVE' ? '已启用' : '已禁用')
    handlePage()
  }
</script>

<style scoped>
  .muted-code {
    margin-top: 4px;
    color: #909399;
    font-size: 12px;
    line-height: 18px;
    word-break: break-all;
  }
</style>
