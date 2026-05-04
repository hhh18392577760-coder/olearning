<template>
  <NuxtLayout>
    <div class="register-disabled">
      <el-result title="暂不开放公开注册" sub-title="企业员工账号由管理员创建、导入或后续通过 HR 系统同步。">
        <template #extra>
          <el-button type="primary" @click="navigateTo('/login')">返回登录</el-button>
        </template>
      </el-result>
    </div>
  </NuxtLayout>
</template>

<script setup>
  useHead({
    title: '公开注册未开放'
  })
</script>

<style lang="scss" scoped>
  .register-disabled {
    width: 1200px;
    min-height: calc(100vh - 200px);
    margin: 0 auto;
    display: flex;
    align-items: center;
    justify-content: center;
  }
</style>
