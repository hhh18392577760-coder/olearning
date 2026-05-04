<template>
  <el-card class="info">
    <template #header>数据统计</template>
    <el-row>
      <el-col :span="8">
        <el-statistic title="今日学习人次" :value="statData.todayStudy || 0" />
      </el-col>
      <el-col :span="8">
        <el-statistic title="昨日学习人次" :value="statData.yesterdayStudy || 0" />
      </el-col>
      <el-col :span="8">
        <el-statistic title="待处理任务" :value="statData.pendingTask || 0" />
      </el-col>
    </el-row>
    <br />
    <el-row>
      <el-col :span="8">
        <router-link to="/users/list">
          <el-statistic title="总用户数" :value="statData.userSum" />
        </router-link>
      </el-col>
      <el-col :span="8">
        <router-link to="/course/list">
          <el-statistic title="总课程数" :value="statData.courseSum" />
        </router-link>
      </el-col>
      <el-col :span="8">
        <el-statistic title="总学习记录" :value="statData.studySum || 0" />
      </el-col>
    </el-row>
  </el-card>
</template>

<script setup>
  import { onMounted, ref } from 'vue'
  import { statApi } from '@/api/dashboard.js'

  const statData = ref({})
  onMounted(() => {
    statApi.data().then((res) => {
      statData.value = res
    })
  })
</script>
<style lang="scss" scoped>
  .info {
    padding: 15px;
    border-radius: 5px;
    font-size: 16px;
  }
</style>
