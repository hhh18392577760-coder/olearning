<template>
  <NuxtLayout>
    <div class="detail_content">
      <div class="detail_body">
        <div class="detail_header clearfix">
          <div class="detail_title">
            <nuxt-link :to="{ path: '/' }">首页</nuxt-link>
            <span>></span>
          </div>
          <div class="detail_title">
            <nuxt-link :to="{ name: 'course-list' }">课程中心</nuxt-link>
            <span>></span>
          </div>
          <div class="detail_title">
            {{ courseInfo.courseName }}
          </div>
        </div>
        <div class="clearfix">
          <div class="video_box">
            <img class="detail_view" :src="courseInfo?.courseLogo" :alt="courseInfo?.courseName" />
            <div class="view_info">
              <div class="view_info_course">
                {{ courseInfo.courseName }}
              </div>
              <div v-if="courseInfo.lecturerResp" class="view_info_item">
                <span class="text_b">讲师名称:</span>{{ courseInfo.lecturerResp.lecturerName }}（{{ courseInfo.lecturerResp.lecturerPosition }}）
              </div>
              <div class="view_info_item"><span class="text_b">学习人数:</span>{{ courseInfo.countStudy }} 人</div>
              <div class="foot_box">
                <button v-if="courseInfo.allowStudy === 1" class="buy_btn" @click="handleStudy">马上学习</button>
                <button v-else-if="!getToken()" class="buy_btn" @click="handleLogin">登录查看</button>
                <button v-else class="disabled_btn" disabled>未分配学习权限</button>
                <div class="handle_info_btn">
                  <div class="collect_btn">
                    <course-collect :course-id="courseInfo.id" :collect-status="courseInfo.courseCollect" />
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
    <div class="main">
      <div class="course_info clearfix">
        <div class="layout_left">
          <el-tabs type="border-card" @tab-click="handleTabClick">
            <el-tab-pane label="课程介绍">
              <div class="introduce" v-html="courseInfo.introduce" />
            </el-tab-pane>
            <el-tab-pane label="课程目录">
              <course-chapter :list="courseInfo.chapterRespList" />
            </el-tab-pane>
            <el-tab-pane label="课程评论" name="comment">
              <course-comment v-if="activeName === 'comment'" :course-id="courseInfo.id" />
            </el-tab-pane>
          </el-tabs>
        </div>
        <div class="layout_right">
          <div class="teacher_info clearfix">
            <span class="head">讲师简介</span>
            <div class="teacher_msg">
              <div v-if="courseInfo.lecturerResp" class="teacher_msg_right">
                <img v-if="courseInfo.lecturerResp.lecturerHead" class="teacher_phone" :src="courseInfo.lecturerResp.lecturerHead" alt="" />
                <img v-else class="teacher_phone" :src="defaultHeadImage" alt="" />
                <div class="teacher_info_content">
                  <span class="teacher_name">{{ courseInfo.lecturerResp.lecturerName }}</span>
                  <br />
                  {{ courseInfo.lecturerResp.lecturerPosition }}
                </div>
              </div>
              <div class="info_box" v-html="courseInfo.lecturerResp?.introduce" />
            </div>
          </div>
        </div>
      </div>
    </div>
  </NuxtLayout>
</template>
<script setup>
  import { courseApi } from '~/api/course.js'
  import { setStorage } from '~/utils/storage.js'
  import defaultHeadImage from '~/assets/image/common_head.jpg'
  const route = useRoute()

  const { data: courseInfo } = await useAsyncData('course-detail' + route.query.id, async () => {
    if (getToken()) {
      return courseApi.userCourseDetail({ courseId: route.query.id })
    }
    return courseApi.courseDetail({ courseId: route.query.id })
  })

  useHead({
    title: courseInfo.value?.courseName,
    meta: [
      { hid: 'keywords', name: 'keywords', content: '企业培训,在线学习' },
      { hid: 'description', name: 'description', content: courseInfo.value?.lecturerResp?.introduce }
    ]
  })

  function handleStudy() {
    useRouter().push('/course/study?id=' + courseInfo.value.id)
  }

  function handleLogin() {
    setStorage('history', window.location.href, 5)
    useRouter().push('/login')
  }

  const activeName = ref('')
  function handleTabClick(tab) {
    activeName.value = tab.props.name
  }
</script>
<style lang="scss" scoped>
  .detail_content {
    background: #fff;
    color: #999;
    font-size: 14px;
    .detail_body {
      width: 1200px;
      margin: 0 auto;
      height: 373px;
    }
    .detail_header {
      .detail_title {
        float: left;
        line-height: 57px;
        margin: 0 5px;
        max-width: 600px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        span {
          margin-left: 10px;
        }
      }
    }

    .video_box {
      overflow: hidden;
      .detail_view {
        float: left;
        width: 504px;
        height: 280px;
        background-size: 100%;
        border-radius: 5px;
      }
      .view_info {
        float: right;
        width: 650px;
        height: 270px;
        position: relative;

        .view_info_item {
          line-height: 30px;
          .text_b {
            margin-right: 20px;
          }
        }

        .view_info_course {
          font-size: 18px;
          margin: 5px 0;
          color: #333;
          height: 25px;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .foot_box {
          position: absolute;
          bottom: 0;
          width: 100%;
          height: 36px;
          display: flex;
          justify-content: space-between;
          align-items: center;
        }

        .buy_btn,
        .disabled_btn {
          display: block;
          width: 136px;
          height: 36px;
          background: #2256f6;
          color: #fff;
          border: none;
          border-radius: 6px;
          line-height: 36px;
          text-align: center;
          font-size: 14px;
        }
        .disabled_btn {
          width: 150px;
          background: #909399;
        }
        .buy_btn:hover {
          text-decoration: none;
          color: #fff;
          cursor: pointer;
        }
        .handle_info_btn {
          display: flex;
          align-items: center;
          color: #999;
          font-size: 14px;
        }
      }
    }
  }

  .course_info {
    margin: 20px 0;
    overflow: hidden;
    .layout_left {
      width: 920px;
      float: left;
      .introduce {
        font-size: 14px;
        line-height: 30px;
        color: #333;
        padding-left: 8px;
      }
    }

    .layout_right {
      width: 260px;
      float: right;
      img {
        width: 50px;
        border-radius: 50px;
      }
      .teacher_info {
        background-color: #fff;
        padding: 20px;
        .head {
          font-size: 18px;
        }
        .teacher_msg_right {
          float: left;
          display: flex;
          padding: 20px 0;
          align-items: center;
          .teacher_info_content {
            margin-left: 10px;
          }
          .teacher_name {
            font-size: 16px;
            font-weight: bold;
          }
        }
        .info_box {
          clear: both;
        }
      }
    }
  }
</style>
