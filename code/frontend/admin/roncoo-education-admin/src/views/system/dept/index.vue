<template>
  <div class="app-container dept-page">
    <div class="page_head">
      <div class="search_bar clearfix">
        <el-form :model="query" inline label-width="80px">
          <el-form-item>
            <el-input v-model="query.keyword" placeholder="部门名称/编码" prefix-icon="Search" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item>
            <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
              <el-option label="启用" value="ACTIVE" />
              <el-option label="停用" value="DISABLED" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuery()">查询</el-button>
            <el-button @click="resetQuery()">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="button_bar">
        <el-button v-permission="'sys:dept:save'" type="primary" @click="openFormModal()">新增部门</el-button>
        <el-button v-permission="'sys:dept:sort'" :disabled="!sortDirty" :loading="sortLoading" @click="saveSort()">保存排序</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="filteredTree" :tree-props="{ children: 'children' }" row-key="id" default-expand-all>
      <el-table-column label="部门名称" min-width="220" prop="deptName">
        <template #default="scope">
          <span class="dept-name">{{ scope.row.deptName }}</span>
          <el-tag v-if="scope.row.parentId === 0" size="small" style="margin-left: 8px">根</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="部门编码" min-width="130" prop="deptCode" />
      <el-table-column label="全路径" min-width="240" prop="deptFullName" show-overflow-tooltip />
      <el-table-column label="负责人ID" width="110" prop="leaderUserId" />
      <el-table-column label="排序" width="150">
        <template #default="scope">
          <div class="sort-actions">
            <span>{{ scope.row.sortNo ?? 0 }}</span>
            <el-button text type="primary" @click="moveDept(scope.row, -1)">上移</el-button>
            <el-button text type="primary" @click="moveDept(scope.row, 1)">下移</el-button>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="scope">
          <el-tag :type="scope.row.status === 'ACTIVE' ? 'success' : 'info'">{{ scope.row.status === 'ACTIVE' ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="160" prop="remark" show-overflow-tooltip />
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="scope">
          <el-button v-permission="'sys:dept:save'" text type="primary" @click="openFormModal(null, scope.row.id)">新增下级</el-button>
          <el-divider direction="vertical" />
          <el-button v-permission="'sys:dept:edit'" text type="primary" @click="openFormModal(scope.row)">编辑</el-button>
          <el-divider direction="vertical" />
          <el-button v-permission="'sys:dept:status'" text type="primary" @click="toggleStatus(scope.row)">
            {{ scope.row.status === 'ACTIVE' ? '停用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <dept-form ref="formRef" @refresh="handlePage" />
  </div>
</template>

<script setup>
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { systemApi } from '@/api/system'
  import DeptForm from './DeptForm.vue'

  const loading = ref(false)
  const sortLoading = ref(false)
  const sortDirty = ref(false)
  const treeData = ref([])
  const query = reactive({
    keyword: '',
    status: ''
  })
  const formRef = ref()

  const filteredTree = computed(() => filterTree(treeData.value, query))

  const handlePage = async () => {
    loading.value = true
    try {
      const res = await systemApi.sysDeptTree()
      treeData.value = normalizeTree(res || [])
      sortDirty.value = false
    } finally {
      loading.value = false
    }
  }

  const handleQuery = () => {}

  const resetQuery = () => {
    query.keyword = ''
    query.status = ''
  }

  const openFormModal = (item, parentId) => {
    formRef.value.onOpen(item, parentId, buildParentOptions(treeData.value, item?.id))
  }

  const toggleStatus = async (row) => {
    const nextStatus = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
    await ElMessageBox.confirm(`确定${nextStatus === 'ACTIVE' ? '启用' : '停用'}该部门？`, '提示', {
      type: 'warning',
      cancelButtonText: '取消',
      confirmButtonText: '确定'
    })
    await systemApi.sysDeptStatus({ id: row.id, status: nextStatus })
    ElMessage.success('操作成功')
    await handlePage()
  }

  const moveDept = (row, direction) => {
    const siblings = findSiblings(treeData.value, row)
    if (!siblings) return
    const index = siblings.findIndex((item) => item.id === row.id)
    const nextIndex = index + direction
    if (index < 0 || nextIndex < 0 || nextIndex >= siblings.length) return
    const target = siblings.splice(index, 1)[0]
    siblings.splice(nextIndex, 0, target)
    siblings.forEach((item, itemIndex) => {
      item.sortNo = itemIndex + 1
    })
    sortDirty.value = true
  }

  const saveSort = async () => {
    sortLoading.value = true
    try {
      await systemApi.sysDeptSort(flattenSort(treeData.value))
      ElMessage.success('排序已保存')
      await handlePage()
    } finally {
      sortLoading.value = false
    }
  }

  const normalizeTree = (list = []) =>
    list
      .map((item) => ({
        ...item,
        children: normalizeTree(item.children || [])
      }))
      .sort((a, b) => (a.sortNo ?? 0) - (b.sortNo ?? 0))

  const filterTree = (list = [], params) => {
    const keyword = (params.keyword || '').trim().toLowerCase()
    return list
      .map((item) => {
        const children = filterTree(item.children || [], params)
        const matchKeyword = !keyword || item.deptName?.toLowerCase().includes(keyword) || item.deptCode?.toLowerCase().includes(keyword)
        const matchStatus = !params.status || item.status === params.status
        if ((matchKeyword && matchStatus) || children.length) {
          return { ...item, children }
        }
        return null
      })
      .filter(Boolean)
  }

  const findSiblings = (list, row) => {
    if ((row.parentId || 0) === 0) return list
    const parent = findNode(list, row.parentId)
    return parent?.children
  }

  const findNode = (list = [], id) => {
    for (const item of list) {
      if (item.id === id) return item
      const child = findNode(item.children || [], id)
      if (child) return child
    }
    return null
  }

  const flattenSort = (list = []) => {
    const result = []
    const walk = (items) => {
      items.forEach((item, index) => {
        result.push({ id: item.id, sort: item.sortNo ?? index + 1 })
        walk(item.children || [])
      })
    }
    walk(list)
    return result
  }

  const buildParentOptions = (list = [], excludeId) =>
    list
      .filter((item) => item.id !== excludeId)
      .map((item) => ({
        id: item.id,
        deptName: item.deptName,
        children: buildParentOptions(item.children || [], excludeId)
      }))

  onMounted(handlePage)
</script>

<style scoped>
  .dept-name {
    font-weight: 500;
  }

  .sort-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }
</style>
