<template>
  <NuxtLayout>
    <div class="main learner-home">
      <div class="home-head">
        <h2>学习首页</h2>
        <nuxt-link :to="{ name: 'course-list' }">进入课程中心</nuxt-link>
      </div>
      <course-list :list="courseList" />
    </div>
  </NuxtLayout>
</template>
<script setup>
  import { indexApi } from '~/api'
  import { courseApi } from '~/api/course.js'

  const { data } = await useAsyncData('website', async () => {
    return indexApi.websiteInfo()
  })
  const { data: courses } = await useAsyncData('home-course-list', async () => {
    return courseApi.courseList({ pageCurrent: 1, pageSize: 8 })
  })
  const courseList = computed(() => courses.value?.list || courses.value?.records || courses.value || [])

  useHead({
    title: data.value?.websiteName || '学习首页',
    meta: [
      { hid: 'keywords', name: 'keywords', content: '企业培训,在线学习' },
      { hid: 'description', name: 'description', content: data.value?.websiteDesc }
    ]
  })
</script>
<style lang="scss" scoped>
  .learner-home {
    min-height: calc(100vh - 150px);
    padding: 20px 0;
  }

  .home-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 10px;

    h2 {
      margin: 0;
      font-size: 22px;
      font-weight: 600;
    }
  }
</style>
