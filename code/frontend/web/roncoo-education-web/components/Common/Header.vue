<template>
  <el-header>
    <div class="top">
      <div v-if="nav" class="top-nav">
        <a href="/"><img v-if="info" :src="info.websiteLogo" alt="" /></a>
        <div v-for="(item, index) in nav" :key="index" class="top-nav-title">
          <nuxt-link v-if="!isExternalUrl(item.navUrl)" :to="{ path: item.navUrl }" :class="{ active: activeUrl === item.navUrl }">
            {{ item.navTitle }}
          </nuxt-link>
          <a v-else :href="item.navUrl" :target="item.target">{{ item.navTitle }}</a>
        </div>
      </div>
      <div v-if="pathUrl !== '/search'" class="top-search">
        <el-input v-model="search" autofocus placeholder="请输入搜索内容" @keyup.enter="handleSearch">
          <template #prefix>
            <img src="https://asset.roncoos.com/static/search.png" alt="" />
          </template>
        </el-input>
      </div>
      <div class="top-user">
        <div v-if="loginStatus">
          <common-user />
        </div>
        <div v-else>
          <nuxt-link :to="{ name: 'login' }">登录</nuxt-link>
        </div>
      </div>
    </div>
  </el-header>
</template>
<script setup>
  import { indexApi } from '~/api/index.js'
  import { getStorage, setStorage } from '~/utils/storage.js'

  const hiddenNavPaths = ['/register', '/account/order']
  const hiddenNavKeywords = ['讲师', '订单', '支付', '注册']

  const info = ref({})
  const nav = ref([])
  const loginStatus = ref(false)
  const pathUrl = useRoute().path
  const search = ref('')
  const activeUrl = ref(useRoute().path)

  onMounted(() => {
    info.value = getStorage('WebsiteInfo')
    if (!info.value) {
      indexApi.websiteInfo().then((res) => {
        setStorage('WebsiteInfo', res, 60)
        info.value = res
      })
    }

    nav.value = filterNav(getStorage('WebsiteNav') || [])
    if (!nav.value.length) {
      indexApi.websiteNav().then((res) => {
        const filtered = filterNav(res)
        setStorage('WebsiteNav', filtered, 60)
        nav.value = filtered
      })
    }
    const token = getToken()
    if (token) {
      loginStatus.value = true
    }
  })

  function filterNav(list = []) {
    return list.filter((item) => {
      const url = item.navUrl || ''
      const title = item.navTitle || ''
      return !hiddenNavPaths.some((path) => url.startsWith(path)) && !hiddenNavKeywords.some((keyword) => title.includes(keyword))
    })
  }

  function handleSearch() {
    useRouter().push({ name: 'search', query: { kw: search.value } })
  }
</script>
<style lang="scss" scoped>
  .el-header {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    background: #fff;
    z-index: 999;
    height: 70px;
    display: flex;
    justify-content: center;
    border: 1px solid #ebeef5;
  }

  .active {
    color: #46c37b;
  }

  .top {
    width: 1200px;
    min-width: 1200px;
    height: 70px;

    display: flex;
    align-items: center;
    justify-content: space-between;

    .top-nav {
      display: flex;
      align-items: center;

      .top-nav-title {
        margin-left: 30px;
        font-size: 18px;
      }
    }

    .top-search {
      .el-input {
        height: 35px;
        line-height: 35px;
      }

      img {
        width: 20px;
        height: 20px;
      }
    }

    .top-user {
      img {
        border-radius: 50%;
      }

      a {
        font-size: 16px;
        margin-left: 10px;
      }
    }

    img {
      height: 35px;
      width: auto;
    }
  }
</style>
