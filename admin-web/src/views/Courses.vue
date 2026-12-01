<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listCourses, saveCourse, deleteCourse, listTeachers, listLessons, saveLesson, listClasses } from '@/api'
import { img } from '@/api/mockdb'

const rows = ref([])
const teachers = ref([])
const classes = ref([])
const loading = ref(false)
const keyword = ref('')
const category = ref('')
const statusFilter = ref('')

const drawer = ref(false)
const currentCourse = ref(null)
const lessons = ref([])

const dialog = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive({})

const categories = ['科技素养', '艺术审美', '体育健康', '人文阅读']

const filtered = computed(() =>
  rows.value.filter((c) => {
    const kw = keyword.value.trim()
    const okKw = !kw || c.name.includes(kw) || (c.teacherName || '').includes(kw)
    const okCat = !category.value || c.category === category.value
    const okStatus = !statusFilter.value || c.status === statusFilter.value
    return okKw && okCat && okStatus
  })
)

const teacherOptions = computed(() => teachers.value.map((t) => ({ label: t.name, value: t.id })))
const classOptions = computed(() => classes.value.map((c) => ({ label: c.name, value: c.id })))

async function fetchData() {
  loading.value = true
  try {
    const res = await listCourses({ page: 1, pageSize: 100 })
    rows.value = res.list
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  const [t, c] = await Promise.all([listTeachers({ page: 1, pageSize: 100 }), listClasses({ page: 1, pageSize: 100 })])
  teachers.value = t.list
  classes.value = c.list
  await fetchData()
})

function openCreate() {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, {
    name: '', category: '科技素养', teacherId: null, totalLesson: 16, classIds: [],
    status: '开课中', intro: '',
    cover: img('after-school class activity, students learning together, bright classroom, photograph', 'landscape_4_3')
  })
  dialog.value = true
}

function openEdit(row) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, JSON.parse(JSON.stringify(row)))
  dialog.value = true
}

async function submit() {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      await saveCourse(form)
      ElMessage.success('课程已保存，课程-班级关系同步更新')
      dialog.value = false
      fetchData()
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      saving.value = false
    }
  })
}

async function remove(row) {
  await ElMessageBox.confirm('删除课程「' + row.name + '」将同时移除其课程-班级绑定，确认继续？', '删除确认', { type: 'warning' })
  await deleteCourse(row.id)
  ElMessage.success('已删除')
  fetchData()
}

async function openLessons(row) {
  currentCourse.value = row
  lessons.value = await listLessons({ courseId: row.id })
  drawer.value = true
}

async function toggleLesson(row) {
  row.status = row.status === '已完成' ? '未开始' : '已完成'
  await saveLesson({ id: row.id, status: row.status })
}

const progress = (c) => Math.round(((c.finishedLesson || 0) / (c.totalLesson || 16)) * 100)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>课程管理</h2>
        <p>维护课后服务课程、授课教师与开课班级，每门课程默认 16 课时并生成课时计划</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>新增课程
      </el-button>
    </div>

    <div class="card card-pad">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索课程 / 教师" clearable style="width: 220px" :prefix-icon="'Search'" />
        <el-select v-model="category" placeholder="全部类别" clearable style="width: 140px">
          <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 130px">
          <el-option label="开课中" value="开课中" />
          <el-option label="已结课" value="已结课" />
        </el-select>
        <div class="spacer"></div>
        <span class="muted">共 {{ filtered.length }} 门课程</span>
      </div>

      <div v-loading="loading" class="course-grid">
        <div v-for="c in filtered" :key="c.id" class="course-card">
          <div class="cover">
            <img :src="c.cover" :alt="c.name" loading="lazy" />
            <span class="status" :class="c.status === '开课中' ? 'on' : 'off'">{{ c.status }}</span>
            <span class="cat">{{ c.category }}</span>
          </div>
          <div class="body">
            <div class="title-row">
              <h3>{{ c.name }}</h3>
              <span class="code">{{ c.code }}</span>
            </div>
            <p class="intro">{{ c.intro }}</p>
            <div class="meta">
              <span><el-icon><Avatar /></el-icon>{{ c.teacherName }}</span>
              <span><el-icon><Collection /></el-icon>{{ c.classNames }}</span>
            </div>
            <div class="nums">
              <div><b>{{ c.studentCount }}</b><span>学生</span></div>
              <div><b>{{ c.workCount }}</b><span>作品</span></div>
              <div><b>{{ c.approvedCount }}</b><span>已通过</span></div>
              <div><b>{{ c.finishedLesson }}/{{ c.totalLesson }}</b><span>课时</span></div>
            </div>
            <div class="progress">
              <div class="pbar"><i :style="{ width: progress(c) + '%' }"></i></div>
              <span>{{ progress(c) }}%</span>
            </div>
            <div class="actions">
              <el-button size="small" @click="openLessons(c)">课时计划</el-button>
              <el-button size="small" text type="primary" @click="openEdit(c)">编辑</el-button>
              <el-button size="small" text type="danger" @click="remove(c)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <el-drawer v-model="drawer" :title="currentCourse ? currentCourse.name + ' · 课时计划' : '课时计划'" size="640px">
      <div class="drawer-head">
        <div>
          <span class="muted">开课班级：{{ currentCourse ? currentCourse.classNames : '' }}</span>
          <span class="muted" style="margin-left: 14px">共 {{ lessons.length }} 课时</span>
        </div>
        <el-tag effect="plain" round>点击状态可切换完成情况</el-tag>
      </div>
      <el-table :data="lessons" size="small" max-height="calc(100vh - 190px)">
        <el-table-column prop="lessonNo" label="课时" width="60" align="center" />
        <el-table-column prop="title" label="教学内容" min-width="210" show-overflow-tooltip />
        <el-table-column prop="planDate" label="计划日期" width="110" />
        <el-table-column label="状态" width="96" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === '已完成' ? 'success' : 'info'" size="small" round effect="light" style="cursor: pointer" @click="toggleLesson(row)">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog v-model="dialog" :title="form.id ? '编辑课程' : '新增课程'" width="720px" destroy-on-close>
      <el-form ref="formRef" :model="form" label-position="top">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="课程名称" prop="name" :rules="[{ required: true, message: '请输入课程名称' }]">
              <el-input v-model="form.name" placeholder="如 创意编程 · Scratch" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程类别">
              <el-select v-model="form.category" style="width: 100%">
                <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="授课教师" prop="teacherId" :rules="[{ required: true, message: '请选择授课教师' }]">
              <el-select v-model="form.teacherId" style="width: 100%" filterable>
                <el-option v-for="t in teacherOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总课时">
              <el-input-number v-model="form.totalLesson" :min="1" :max="40" style="width: 100%" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="开课班级" prop="classIds" :rules="[{ required: true, message: '请至少选择一个班级' }]">
              <el-select v-model="form.classIds" multiple filterable style="width: 100%" placeholder="可多选">
                <el-option v-for="c in classOptions" :key="c.value" :label="c.label" :value="c.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程状态">
              <el-radio-group v-model="form.status">
                <el-radio-button value="开课中">开课中</el-radio-button>
                <el-radio-button value="已结课">已结课</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="封面图地址">
              <el-input v-model="form.cover" placeholder="图片 URL" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="课程简介">
              <el-input v-model="form.intro" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
}

.course-card {
  border: 1px solid var(--line);
  border-radius: 14px;
  overflow: hidden;
  background: #fff;
  transition: all 0.18s ease;
}

.course-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 26px rgba(23, 35, 61, 0.08);
}

.cover {
  position: relative;
  height: 132px;
  background: #eef2fa;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.status {
  position: absolute;
  top: 10px;
  right: 10px;
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 999px;
  color: #fff;
}

.status.on {
  background: rgba(18, 165, 109, 0.9);
}

.status.off {
  background: rgba(100, 116, 139, 0.85);
}

.cat {
  position: absolute;
  left: 10px;
  bottom: 10px;
  background: rgba(12, 26, 51, 0.72);
  color: #dbe6ff;
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 999px;
}

.body {
  padding: 14px 15px 12px;
}

.title-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.title-row h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.code {
  font-size: 11px;
  color: #94a3b8;
  font-family: monospace;
  flex-shrink: 0;
}

.intro {
  margin: 6px 0 10px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-sub);
  height: 38px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.meta {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: #475569;
  margin-bottom: 10px;
}

.meta span {
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
}

.nums {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  background: #f7f9fe;
  border-radius: 9px;
  padding: 8px 0;
}

.nums div {
  text-align: center;
  border-right: 1px solid #eaeff8;
}

.nums div:last-child {
  border-right: none;
}

.nums b {
  display: block;
  font-size: 13.5px;
}

.nums span {
  font-size: 10.5px;
  color: var(--text-sub);
}

.progress {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 10px 0 4px;
  font-size: 11px;
  color: var(--text-sub);
}

.pbar {
  flex: 1;
  height: 5px;
  background: #eef2f9;
  border-radius: 4px;
  overflow: hidden;
}

.pbar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #8fb1ff, #2f62f0);
}

.actions {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed #eef2f9;
}

.drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
</style>
