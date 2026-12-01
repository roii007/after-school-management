<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listWorks, auditWork, getWork, listCourses, listComments, createComment, listTemplates } from '@/api'

const status = ref('pending')
const keyword = ref('')
const courseId = ref('')
const page = ref(1)
const size = ref(8)
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const allWorks = ref([])
const courses = ref([])
const templates = ref([])

const drawer = ref(false)
const detail = ref(null)
const auditForm = reactive({ level: 'B', remark: '' })
const submitting = ref(false)
const commentForm = reactive({ content: '', level: 'B' })
const commenting = ref(false)

const tabs = computed(() => [
  { key: 'pending', label: '待审核', count: allWorks.value.filter((w) => w.status === 'pending').length },
  { key: 'approved', label: '已通过', count: allWorks.value.filter((w) => w.status === 'approved').length },
  { key: 'rejected', label: '已驳回', count: allWorks.value.filter((w) => w.status === 'rejected').length },
  { key: '', label: '全部作品', count: allWorks.value.length }
])

async function fetchAll() {
  const res = await listWorks({ page: 1, pageSize: 500 })
  allWorks.value = res.list
}

async function fetchData() {
  loading.value = true
  try {
    const res = await listWorks({
      page: page.value,
      pageSize: size.value,
      keyword: keyword.value,
      filters: { status: status.value, courseId: courseId.value }
    })
    rows.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  const [c, t] = await Promise.all([listCourses({ page: 1, pageSize: 100 }), listTemplates()])
  courses.value = c.list
  templates.value = t
  await Promise.all([fetchAll(), fetchData()])
})

function switchTab(key) {
  status.value = key
  page.value = 1
  fetchData()
}

function search() {
  page.value = 1
  fetchData()
}

async function openDetail(row) {
  detail.value = await getWork(row.id)
  auditForm.level = 'B'
  auditForm.remark = ''
  commentForm.content = ''
  commentForm.level = 'B'
  drawer.value = true
}

async function submitAudit(pass) {
  if (!pass && !auditForm.remark.trim()) {
    ElMessage.warning('驳回时请填写驳回原因，便于教师与学生改进')
    return
  }
  submitting.value = true
  try {
    await auditWork({ id: detail.value.id, pass, remark: auditForm.remark, level: auditForm.level })
    ElMessage.success(pass ? '审核通过，已按积分规则发放积分' : '已驳回')
    drawer.value = false
    await Promise.all([fetchAll(), fetchData()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}

async function submitComment() {
  if (!commentForm.content.trim()) {
    ElMessage.warning('请填写点评内容')
    return
  }
  commenting.value = true
  try {
    await createComment({ workId: detail.value.id, content: commentForm.content, level: commentForm.level })
    ElMessage.success('点评已发布，积分已按等级发放')
    commentForm.content = ''
    detail.value = await getWork(detail.value.id)
    await fetchAll()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    commenting.value = false
  }
}

function useTemplate(t) {
  commentForm.content = t.content
  commentForm.level = t.level
}

const statusMap = {
  pending: { text: '待审核', type: 'warning' },
  approved: { text: '已通过', type: 'success' },
  rejected: { text: '已驳回', type: 'danger' }
}
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>作品审核</h2>
        <p>学生作品经教师审核后进入点评环节，审核通过即触发积分规则结算并写入积分流水</p>
      </div>
      <el-tag effect="plain" round type="warning">
        <el-icon><Bell /></el-icon> 待审核 {{ tabs[0].count }} 份
      </el-tag>
    </div>

    <div class="card card-pad">
      <div class="tabs">
        <button v-for="t in tabs" :key="t.key" class="tab" :class="{ active: status === t.key }" @click="switchTab(t.key)">
          {{ t.label }}
          <span class="count">{{ t.count }}</span>
        </button>
      </div>

      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索作品 / 学生" clearable style="width: 220px" :prefix-icon="'Search'" @keyup.enter="search" @clear="search" />
        <el-select v-model="courseId" placeholder="全部课程" clearable style="width: 180px" @change="search">
          <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <div class="spacer"></div>
        <span class="muted">点击行查看作品详情并完成审核</span>
      </div>

      <el-table v-loading="loading" :data="rows" stripe @row-click="openDetail">
        <el-table-column label="作品" min-width="280">
          <template #default="{ row }">
            <div class="work-cell">
              <div class="cover">
                <img :src="row.cover" :alt="row.title" loading="lazy" />
                <span v-if="row.type === 'video'" class="badge-video"><el-icon><VideoPlay /></el-icon></span>
              </div>
              <div class="work-meta">
                <strong>{{ row.title }}</strong>
                <span class="muted">{{ row.courseName }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="studentName" label="学生" width="96" />
        <el-table-column prop="className" label="班级" width="110" />
        <el-table-column label="提交时间" width="150">
          <template #default="{ row }"><span class="muted">{{ row.submitAt }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusMap[row.status].type" size="small" round effect="light">{{ statusMap[row.status].text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="点评" width="70" align="center">
          <template #default="{ row }"><span class="muted">{{ row.commentCount }} 条</span></template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="right" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="openDetail(row)">查看</el-button>
            <el-button v-if="row.status === 'pending'" link type="warning" @click.stop="openDetail(row)">审核</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <span class="muted">共 {{ total }} 份作品</span>
        <el-pagination v-model:current-page="page" v-model:page-size="size" layout="prev, pager, next" :total="total" background @current-change="fetchData" />
      </div>
    </div>

    <el-drawer v-model="drawer" :title="detail ? detail.title : '作品详情'" size="720px">
      <template v-if="detail">
        <div class="media">
          <img :src="detail.cover" :alt="detail.title" />
          <span v-if="detail.type === 'video'" class="media-mark"><el-icon :size="26"><VideoPlay /></el-icon>视频作品 · 演示环境展示封面帧</span>
        </div>

        <div class="info-row">
          <div>
            <span class="muted">提交学生</span>
            <strong>{{ detail.studentName }}</strong>
          </div>
          <div>
            <span class="muted">学号</span>
            <strong>{{ detail.studentNo }}</strong>
          </div>
          <div>
            <span class="muted">班级 / 课程</span>
            <strong>{{ detail.className }} · {{ detail.courseName }}</strong>
          </div>
          <div>
            <span class="muted">提交时间</span>
            <strong>{{ detail.submitAt }}</strong>
          </div>
        </div>

        <div class="block">
          <h4>创作说明</h4>
          <p class="desc">{{ detail.desc || '学生未填写创作说明' }}</p>
        </div>

        <div class="block">
          <h4>审核结论</h4>
          <div v-if="detail.status !== 'pending'" class="audit-result" :class="detail.status">
            <div class="flex">
              <el-tag :type="statusMap[detail.status].type" round>{{ statusMap[detail.status].text }}</el-tag>
              <span class="muted">{{ detail.auditedBy }} · {{ detail.auditedAt }}</span>
              <span class="spacer"></span>
              <span class="muted">发放积分 {{ detail.points }}</span>
            </div>
            <p>{{ detail.auditRemark || '—' }}</p>
          </div>
          <template v-else>
            <el-radio-group v-model="auditForm.level" style="margin-bottom: 12px">
              <el-radio-button value="A">A · 优秀</el-radio-button>
              <el-radio-button value="B">B · 良好</el-radio-button>
              <el-radio-button value="C">C · 合格</el-radio-button>
            </el-radio-group>
            <el-input v-model="auditForm.remark" type="textarea" :rows="3" placeholder="审核意见（驳回时必填，将同步给学生与家长）" />
            <div class="audit-actions">
              <el-button type="danger" plain :loading="submitting" @click="submitAudit(false)">
                <el-icon><CloseBold /></el-icon>驳回
              </el-button>
              <el-button type="primary" :loading="submitting" @click="submitAudit(true)">
                <el-icon><Select /></el-icon>审核通过并发放积分
              </el-button>
            </div>
          </template>
        </div>

        <div class="block">
          <h4>教师点评 <span class="muted">（{{ detail.comments.length }} 条）</span></h4>
          <div v-for="c in detail.comments" :key="c.id" class="comment">
            <div class="c-head">
              <strong>{{ c.teacherName }}</strong>
              <el-tag size="small" :type="c.level === 'A' ? 'success' : c.level === 'B' ? 'primary' : 'warning'" round>{{ c.level }} 级 · +{{ c.score }} 积分</el-tag>
              <span class="muted">{{ c.createdAt }}</span>
            </div>
            <p>{{ c.content }}</p>
          </div>
          <el-empty v-if="!detail.comments.length" description="暂无点评" :image-size="60" />

          <div class="comment-form">
            <div class="flex" style="margin-bottom: 8px">
              <el-radio-group v-model="commentForm.level" size="small">
                <el-radio-button value="A">A</el-radio-button>
                <el-radio-button value="B">B</el-radio-button>
                <el-radio-button value="C">C</el-radio-button>
              </el-radio-group>
              <div class="spacer"></div>
              <el-dropdown @command="useTemplate">
                <el-button size="small" text type="primary">使用模板<el-icon><ArrowDown /></el-icon></el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-for="t in templates" :key="t.id" :command="t">{{ t.name }}</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
            <el-input v-model="commentForm.content" type="textarea" :rows="3" placeholder="填写点评内容，发布后自动按等级发放积分" />
            <div class="audit-actions">
              <el-button type="primary" :loading="commenting" @click="submitComment">发布点评</el-button>
            </div>
          </div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.tabs {
  display: flex;
  gap: 6px;
  padding: 4px;
  background: #f4f7fd;
  border-radius: 10px;
  width: fit-content;
  margin-bottom: 14px;
}

.tab {
  border: none;
  background: transparent;
  padding: 7px 14px;
  border-radius: 8px;
  font-size: 13px;
  color: #5b6b88;
  cursor: pointer;
  font-family: inherit;
  display: flex;
  align-items: center;
  gap: 6px;
  transition: all 0.15s ease;
}

.tab.active {
  background: #fff;
  color: var(--brand);
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(23, 35, 61, 0.08);
}

.count {
  font-size: 11px;
  background: #e8eefb;
  color: #64748b;
  border-radius: 999px;
  padding: 1px 7px;
}

.tab.active .count {
  background: #eaf0ff;
  color: var(--brand);
}

.work-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cover {
  position: relative;
  width: 62px;
  height: 44px;
  border-radius: 8px;
  overflow: hidden;
  background: #eef2fa;
  flex-shrink: 0;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.badge-video {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: #fff;
  background: rgba(12, 26, 51, 0.35);
}

.work-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.work-meta strong {
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}

.media {
  position: relative;
  border-radius: 12px;
  overflow: hidden;
  background: #0d1c36;
  height: 260px;
}

.media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.media-mark {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: rgba(8, 18, 38, 0.45);
  color: #fff;
  font-size: 12.5px;
}

.info-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin: 16px 0 6px;
}

.info-row div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.info-row strong {
  font-size: 13px;
}

.block {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
}

.block h4 {
  margin: 0 0 10px;
  font-size: 14px;
}

.desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.8;
  color: #475569;
  background: #f7f9fe;
  border-radius: 9px;
  padding: 12px 14px;
}

.audit-result {
  border-radius: 10px;
  padding: 12px 14px;
  background: #f6fbf8;
  border: 1px solid #d9f0e5;
}

.audit-result.rejected {
  background: #fef5f5;
  border-color: #fbdcdc;
}

.audit-result p {
  margin: 8px 0 0;
  font-size: 13px;
  color: #475569;
}

.audit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 12px;
}

.comment {
  border-left: 3px solid #dbe6ff;
  padding: 2px 0 2px 12px;
  margin-bottom: 14px;
}

.c-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.c-head strong {
  font-size: 13px;
}

.comment p {
  margin: 6px 0 0;
  font-size: 13px;
  line-height: 1.75;
  color: #475569;
}

.comment-form {
  background: #f7f9fe;
  border-radius: 10px;
  padding: 12px;
}
</style>
