<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import {
  getSession, getTeacherHome, getTeacherWorks, listStudents, submitWork,
  auditWork, createComment, getParentHome, parentBind, redeem, listPickup, logout
} from '@/api'
import { img } from '@/api/mockdb'

const router = useRouter()
const session = getSession() || {}
const mode = ref(session.roleCode === 'parent' ? 'parent' : 'teacher')
// 仅管理端角色可返回管理端，教师/家长固定在移动端
const canEnterAdmin = ['admin', 'academic', 'auditor'].includes(session.roleCode)

/* ---------------- 教师端 ---------------- */
const teacher = ref(null)
const teacherWorks = ref([])
const myStudents = ref([])
const teacherTab = ref('pending')
const workDetail = ref(null)
const detailVisible = ref(false)
const commentText = ref('')
const commentLevel = ref('B')
const uploading = ref(false)
const uploadVisible = ref(false)
const uploadForm = reactive({ studentId: null, courseId: null, title: '', type: 'image', desc: '' })

const teacherId = computed(() => session.teacherId || 1)

async function loadTeacher() {
  teacher.value = await getTeacherHome(teacherId.value)
  teacherWorks.value = await getTeacherWorks(teacherId.value)
  const all = await listStudents({ page: 1, pageSize: 300 })
  const classIds = teacher.value.classes.map((c) => c.id)
  myStudents.value = all.list.filter((s) => classIds.includes(s.classId))
}

const pendingWorks = computed(() => teacherWorks.value.filter((w) => w.status === 'pending'))
const approvedWorks = computed(() => teacherWorks.value.filter((w) => w.status === 'approved'))

function openWork(w) {
  workDetail.value = w
  commentText.value = ''
  commentLevel.value = 'B'
  detailVisible.value = true
}

async function doAudit(pass) {
  try {
    await auditWork({ id: workDetail.value.id, pass, remark: pass ? '作品完整，表达清晰' : '请补充创作说明后重新提交', level: 'B' })
    ElMessage.success(pass ? '审核通过' : '已驳回')
    detailVisible.value = false
    await loadTeacher()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function doComment() {
  if (!commentText.value.trim()) {
    ElMessage.warning('请填写点评内容')
    return
  }
  await createComment({ workId: workDetail.value.id, content: commentText.value, level: commentLevel.value })
  ElMessage.success('点评已发布，积分已发放')
  commentText.value = ''
  detailVisible.value = false
  await loadTeacher()
}

function openUpload() {
  Object.assign(uploadForm, {
    studentId: myStudents.value[0] ? myStudents.value[0].id : null,
    courseId: teacher.value.courses[0] ? teacher.value.courses[0].id : null,
    title: '', type: 'image', desc: ''
  })
  uploadVisible.value = true
}

async function doUpload() {
  if (!uploadForm.title.trim()) {
    ElMessage.warning('请填写作品标题')
    return
  }
  uploading.value = true
  try {
    await submitWork({
      ...uploadForm,
      cover: img('student after-school project work photo, colorful, classroom', 'landscape_4_3')
    })
    ElMessage.success('作品已提交，等待审核')
    uploadVisible.value = false
    await loadTeacher()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    uploading.value = false
  }
}

/* ---------------- 家长端 ---------------- */
const parent = ref(null)
const parentTab = ref('works')
const bindForm = reactive({ studentNo: '', studentName: '', phone: '' })
const binding = ref(false)
const pickup = ref([])
const redeemVisible = ref(false)
const redeemPrize = ref(null)
const redeemPickupId = ref(1)
const courseVisible = ref(false)

async function loadParent() {
  if (!bindForm.studentNo) {
    parent.value = null
    return
  }
  parent.value = await getParentHome(bindForm.studentNo)
}

function openCourses() {
  if (!parent.value || !parent.value.courses.length) {
    ElMessage.info('暂无在学课程')
    return
  }
  courseVisible.value = true
}

function courseProgress(c) {
  const total = Number(c.totalLesson || c.lessonTotal || 0)
  const finished = Number(c.finished ?? c.finishedLesson ?? 0)
  return total ? Math.min(100, Math.round((finished / total) * 100)) : 0
}

async function doBind() {
  if (!bindForm.studentNo || !bindForm.studentName) {
    ElMessage.warning('请填写学号与姓名')
    return
  }
  if (!bindForm.phone) {
    ElMessage.warning('请填写监护人手机号')
    return
  }
  binding.value = true
  try {
    await parentBind({ ...bindForm })
    ElMessage.success('绑定成功')
    await loadParent()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    binding.value = false
  }
}

function fillDemo() {
  bindForm.studentNo = '20241001'
  bindForm.studentName = '陈子涵'
  bindForm.phone = '13800001111'
}

async function doLogout() {
  await logout()
  ElMessage.success('已退出登录')
  router.replace('/login')
}

function openRedeem(p) {
  redeemPrize.value = p
  redeemPickupId.value = 1
  redeemVisible.value = true
}

async function doRedeem() {
  try {
    await redeem({ studentId: parent.value.student.id, prizeId: redeemPrize.value.id, pickupId: redeemPickupId.value })
    ElMessage.success('兑换申请已提交，等待审核')
    redeemVisible.value = false
    await loadParent()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(async () => {
  pickup.value = await listPickup()
  if (session.roleCode === 'teacher' || session.roleCode === 'admin' || session.roleCode === 'academic') {
    await loadTeacher()
  }
  if (session.roleCode === 'parent') {
    bindForm.studentNo = '20241001'
    bindForm.studentName = '陈子涵'
    await loadParent()
  }
})
</script>

<template>
  <div class="mobile-page">
    <div class="phone">
      <div class="statusbar">
        <span>9:41</span>
        <span class="dots"><i></i><i></i><i></i></span>
        <span>5G ▮</span>
      </div>

      <div class="m-head">
        <div class="m-title">
          <span v-if="canEnterAdmin" class="back" @click="router.push('/dashboard')">‹</span>
          <span v-else class="back"></span>
          <span>课后成长</span>
          <el-icon v-if="canEnterAdmin" class="m-actions" @click="router.push('/dashboard')"><Grid /></el-icon>
          <span v-else class="logout" @click="doLogout">退出</span>
        </div>
        <div v-if="canEnterAdmin" class="seg">
          <button :class="{ on: mode === 'teacher' }" @click="mode = 'teacher'">教师端</button>
          <button :class="{ on: mode === 'parent' }" @click="mode = 'parent'">家长端</button>
        </div>
      </div>

      <div class="m-body">
        <!-- 教师端 -->
        <template v-if="mode === 'teacher' && teacher">
          <div class="hero">
            <div class="hero-top">
              <div class="hero-avatar">{{ teacher.teacher.name.slice(0, 1) }}</div>
              <div>
                <strong>{{ teacher.teacher.name }} 老师</strong>
                <span>{{ teacher.teacher.subject }} · {{ teacher.teacher.title }}</span>
              </div>
              <el-button size="small" class="upload-btn" @click="openUpload"><el-icon><Plus /></el-icon>上传作品</el-button>
            </div>
            <div class="hero-stats">
              <div><b>{{ teacher.stats.classCount }}</b><span>任教班级</span></div>
              <div><b>{{ teacher.stats.studentCount }}</b><span>学生</span></div>
              <div><b>{{ teacher.stats.pending }}</b><span>待审核</span></div>
              <div><b>{{ teacher.stats.works }}</b><span>作品</span></div>
            </div>
          </div>

          <div class="section">
            <div class="s-head"><h4>我的班级</h4><span>仅展示本人任教班级</span></div>
            <div class="class-scroll">
              <div v-for="c in teacher.classes" :key="c.id" class="class-chip">
                <strong>{{ c.name }}</strong>
                <span>{{ c.studentCount }} 人</span>
                <em>{{ c.courseNames }}</em>
              </div>
            </div>
          </div>

          <div class="section">
            <div class="s-head">
              <h4>作品批阅</h4>
              <div class="mini-tabs">
                <button :class="{ on: teacherTab === 'pending' }" @click="teacherTab = 'pending'">待审核 {{ pendingWorks.length }}</button>
                <button :class="{ on: teacherTab === 'done' }" @click="teacherTab = 'done'">已通过 {{ approvedWorks.length }}</button>
              </div>
            </div>
            <div class="work-list">
              <div v-for="w in (teacherTab === 'pending' ? pendingWorks : approvedWorks)" :key="w.id" class="work-item" @click="openWork(w)">
                <img :src="w.cover" alt="" loading="lazy" />
                <div class="wi-info">
                  <strong>{{ w.title }}</strong>
                  <span>{{ w.studentName }} · {{ w.className }}</span>
                  <span class="muted">{{ w.submitAt }}</span>
                </div>
                <el-tag size="small" :type="w.status === 'pending' ? 'warning' : 'success'" round>
                  {{ w.status === 'pending' ? '待审核' : '已通过' }}
                </el-tag>
              </div>
              <el-empty v-if="!(teacherTab === 'pending' ? pendingWorks : approvedWorks).length" description="暂无作品" :image-size="60" />
            </div>
          </div>

          <div class="section">
            <div class="s-head"><h4>我任教的课程</h4></div>
            <div v-for="c in teacher.courses" :key="c.id" class="course-line">
              <div class="cl-cover"><img :src="c.cover" alt="" loading="lazy" /></div>
              <div class="cl-info">
                <strong>{{ c.name }}</strong>
                <span>{{ c.classNames }}</span>
                <div class="cl-bar"><i :style="{ width: (c.finished / 16) * 100 + '%' }"></i></div>
              </div>
              <span class="cl-num">{{ c.finished }}/16</span>
            </div>
          </div>
        </template>

        <!-- 家长端：未绑定 -->
        <template v-else-if="mode === 'parent' && !parent">
          <div class="bind-hero">
            <div class="bind-icon"><el-icon :size="26"><UserFilled /></el-icon></div>
            <h3>绑定学生学号</h3>
            <p>绑定后可查看孩子的作品、教师点评与积分情况</p>
          </div>
          <div class="bind-card">
            <el-form label-position="top">
              <el-form-item label="学生学号"><el-input v-model="bindForm.studentNo" placeholder="请输入学号" /></el-form-item>
              <el-form-item label="学生姓名"><el-input v-model="bindForm.studentName" placeholder="请输入姓名" /></el-form-item>
              <el-form-item label="家长手机号"><el-input v-model="bindForm.phone" placeholder="用于接收通知（选填）" /></el-form-item>
            </el-form>
            <el-button type="primary" class="full" :loading="binding" @click="doBind">确认绑定</el-button>
            <el-button text class="full" @click="fillDemo">填入演示学号</el-button>
          </div>
        </template>

        <!-- 家长端：已绑定 -->
        <template v-else-if="mode === 'parent' && parent">
          <div class="parent-hero">
            <div class="ph-top">
              <div class="ph-avatar">{{ parent.student.name.slice(0, 1) }}</div>
              <div class="ph-info">
                <strong>{{ parent.student.name }}</strong>
                <span>{{ parent.student.schoolName }} · {{ parent.student.className }}</span>
                <span class="muted">学号 {{ parent.student.no }}</span>
              </div>
              <div class="ph-points">
                <b>{{ parent.student.points }}</b>
                <span>积分</span>
              </div>
            </div>
            <div class="ph-stats">
              <div><b>{{ parent.stats.works }}</b><span>作品</span></div>
              <div><b>{{ parent.stats.approved }}</b><span>已通过</span></div>
              <div><b>{{ parent.stats.comments }}</b><span>教师点评</span></div>
              <div class="stat-link" @click="openCourses"><b>{{ parent.courses.length }}</b><span>在学课程 ›</span></div>
            </div>
          </div>

          <div class="p-tabs">
            <button :class="{ on: parentTab === 'works' }" @click="parentTab = 'works'">作品</button>
            <button :class="{ on: parentTab === 'points' }" @click="parentTab = 'points'">积分</button>
            <button :class="{ on: parentTab === 'prizes' }" @click="parentTab = 'prizes'">兑换</button>
          </div>

          <template v-if="parentTab === 'works'">
            <div v-for="w in parent.works" :key="w.id" class="p-work">
              <div class="pw-cover"><img :src="w.cover" alt="" loading="lazy" /><span v-if="w.type === 'video'" class="pw-play">▶</span></div>
              <div class="pw-body">
                <div class="pw-top">
                  <strong>{{ w.title }}</strong>
                  <el-tag size="small" :type="w.status === 'approved' ? 'success' : w.status === 'pending' ? 'warning' : 'danger'" round>
                    {{ w.status === 'approved' ? '已通过' : w.status === 'pending' ? '审核中' : '已驳回' }}
                  </el-tag>
                </div>
                <span class="muted">{{ w.courseName }} · {{ w.submitAt }}</span>
                <div v-for="c in w.comments" :key="c.id" class="pw-comment">
                  <div class="pc-head"><b>{{ c.teacherName }}</b><em>{{ c.level }} 级</em><span>{{ c.createdAt.slice(5) }}</span></div>
                  <p>{{ c.content }}</p>
                </div>
                <p v-if="w.status === 'rejected'" class="reject">驳回原因：{{ w.auditRemark }}</p>
              </div>
            </div>
            <el-empty v-if="!parent.works.length" description="还没有提交作品" :image-size="70" />
          </template>

          <template v-else-if="parentTab === 'points'">
            <div class="point-balance">
              <span>当前可用积分</span>
              <b>{{ parent.student.points }}</b>
              <em>积分可用于兑换奖品</em>
            </div>
            <div class="log-list">
              <div v-for="l in parent.logs" :key="l.id" class="log-item">
                <div class="li-left">
                  <strong>{{ l.type }}</strong>
                  <span>{{ l.reason }}</span>
                  <span class="muted">{{ l.createdAt }}</span>
                </div>
                <div class="li-change" :class="l.change >= 0 ? 'pos' : 'neg'">{{ l.change > 0 ? '+' : '' }}{{ l.change }}</div>
              </div>
              <el-empty v-if="!parent.logs.length" description="暂无积分记录" :image-size="60" />
            </div>
          </template>

          <template v-else>
            <div class="prize-list">
              <div v-for="p in parent.prizes" :key="p.id" class="p-prize">
                <img :src="p.image" alt="" loading="lazy" />
                <div class="pp-info">
                  <strong>{{ p.name }}</strong>
                  <span class="pp-pt"><el-icon><Coin /></el-icon>{{ p.points }} 积分</span>
                  <span class="muted">剩余 {{ p.stock }} 件</span>
                </div>
                <el-button size="small" type="primary" round :disabled="p.stock <= 0 || parent.student.points < p.points" @click="openRedeem(p)">
                  {{ p.stock <= 0 ? '已兑完' : parent.student.points < p.points ? '积分不足' : '兑换' }}
                </el-button>
              </div>
            </div>
            <div class="section" v-if="parent.orders.length">
              <div class="s-head"><h4>我的兑换</h4></div>
              <div v-for="o in parent.orders" :key="o.id" class="order-line">
                <div>
                  <strong>{{ o.prizeName }}</strong>
                  <span class="muted">{{ o.createdAt }} · -{{ o.points }} 积分</span>
                </div>
                <el-tag size="small" :type="o.status === 'delivered' ? 'success' : o.status === 'rejected' ? 'danger' : 'warning'" round>
                  {{ { pending: '待审核', approved: '待领取', delivered: '已领取', rejected: '已驳回' }[o.status] }}
                </el-tag>
              </div>
            </div>
          </template>
        </template>
      </div>

      <div v-if="canEnterAdmin" class="tabbar">
        <div class="tb-item" :class="{ on: mode === 'teacher' }" @click="mode = 'teacher'">
          <el-icon><Notebook /></el-icon><span>教学</span>
        </div>
        <div class="tb-item" :class="{ on: mode === 'parent' }" @click="mode = 'parent'">
          <el-icon><User /></el-icon><span>成长</span>
        </div>
        <div class="tb-item" @click="router.push('/dashboard')">
          <el-icon><Monitor /></el-icon><span>管理端</span>
        </div>
      </div>
    </div>

    <!-- 作品详情 / 批阅 -->
    <el-dialog v-model="detailVisible" :title="workDetail ? workDetail.title : '作品详情'" width="560px">
      <template v-if="workDetail">
        <img :src="workDetail.cover" class="d-cover" alt="" />
        <div class="d-meta">
          <span>{{ workDetail.studentName }} · {{ workDetail.className }}</span>
          <span class="muted">{{ workDetail.submitAt }}</span>
        </div>
        <p class="d-desc">{{ workDetail.desc }}</p>
        <template v-if="workDetail.status === 'pending'">
          <div class="d-actions">
            <el-button type="danger" plain @click="doAudit(false)">驳回</el-button>
            <el-button type="primary" @click="doAudit(true)">审核通过</el-button>
          </div>
        </template>
        <template v-else>
          <div class="d-comment">
            <div class="flex" style="margin-bottom: 8px">
              <span class="muted">点评等级</span>
              <el-radio-group v-model="commentLevel" size="small">
                <el-radio-button value="A">A</el-radio-button>
                <el-radio-button value="B">B</el-radio-button>
                <el-radio-button value="C">C</el-radio-button>
              </el-radio-group>
            </div>
            <el-input v-model="commentText" type="textarea" :rows="3" placeholder="写下你的点评..." />
            <el-button type="primary" style="margin-top: 10px; width: 100%" @click="doComment">发布点评并发放积分</el-button>
          </div>
        </template>
      </template>
    </el-dialog>

    <!-- 上传作品 -->
    <el-dialog v-model="uploadVisible" title="上传作品" width="520px">
      <el-form label-position="top">
        <el-form-item label="学生">
          <el-select v-model="uploadForm.studentId" filterable style="width: 100%">
            <el-option v-for="s in myStudents" :key="s.id" :label="s.name + ' · ' + s.className" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属课程">
          <el-select v-model="uploadForm.courseId" style="width: 100%">
            <el-option v-for="c in teacher ? teacher.courses : []" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="作品标题"><el-input v-model="uploadForm.title" placeholder="如 我的第一个动画作品" /></el-form-item>
        <el-form-item label="作品类型">
          <el-radio-group v-model="uploadForm.type">
            <el-radio-button value="image">图片</el-radio-button>
            <el-radio-button value="video">视频</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="创作说明"><el-input v-model="uploadForm.desc" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="doUpload">提交作品</el-button>
      </template>
    </el-dialog>

    <!-- 兑换 -->
    <el-dialog v-model="redeemVisible" title="兑换奖品" width="420px">
      <template v-if="redeemPrize">
        <div class="redeem-box">
          <img :src="redeemPrize.image" alt="" />
          <div>
            <strong>{{ redeemPrize.name }}</strong>
            <p>消耗 {{ redeemPrize.points }} 积分，当前余额 {{ parent ? parent.student.points : 0 }}</p>
          </div>
        </div>
        <el-form label-position="top">
          <el-form-item label="领取点">
            <el-select v-model="redeemPickupId" style="width: 100%">
              <el-option v-for="p in pickup" :key="p.id" :label="p.name + '（' + p.address + '）'" :value="p.id" />
            </el-select>
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="redeemVisible = false">取消</el-button>
        <el-button type="primary" @click="doRedeem">提交兑换申请</el-button>
      </template>
    </el-dialog>

    <!-- 在学课程详情 -->
    <el-dialog v-model="courseVisible" title="在学课程" width="480px">
      <div class="course-detail">
        <div v-for="c in (parent ? parent.courses : [])" :key="c.id" class="cd-item">
          <div class="cd-cover"><img :src="c.cover" alt="" loading="lazy" /></div>
          <div class="cd-body">
            <div class="cd-top">
              <strong>{{ c.name }}</strong>
              <el-tag v-if="c.category" size="small" round>{{ c.category }}</el-tag>
            </div>
            <span class="muted">
              {{ c.teacherName ? c.teacherName + ' 老师 · ' : '' }}{{ c.classNames || (parent ? parent.student.className : '') }}
            </span>
            <p v-if="c.intro" class="cd-intro">{{ c.intro }}</p>
            <div class="cd-bar"><i :style="{ width: courseProgress(c) + '%' }"></i></div>
            <span class="muted">
              已完成 {{ c.finished ?? c.finishedLesson ?? 0 }} / {{ c.totalLesson || c.lessonTotal || 0 }} 课时 · {{ courseProgress(c) }}%
            </span>
          </div>
        </div>
        <el-empty v-if="!parent || !parent.courses.length" description="暂无在学课程" :image-size="60" />
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.mobile-page {
  min-height: 100vh;
  background: linear-gradient(160deg, #eef3fb, #dfe9fb 60%, #e9f1fd);
  display: flex;
  justify-content: center;
  padding: 28px 16px;
}

.phone {
  width: 430px;
  max-width: 100%;
  background: #f5f7fc;
  border-radius: 26px;
  overflow: hidden;
  box-shadow: 0 24px 60px rgba(23, 35, 61, 0.18);
  display: flex;
  flex-direction: column;
  height: calc(100vh - 56px);
  min-height: 640px;
  position: relative;
}

.statusbar {
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  font-size: 11px;
  color: #fff;
  background: linear-gradient(135deg, #2f62f0, #1d47c4);
}

.dots {
  display: flex;
  gap: 3px;
}

.dots i {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.7);
}

.m-head {
  background: linear-gradient(135deg, #2f62f0, #1d47c4);
  color: #fff;
  padding: 4px 16px 16px;
}

.m-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 15px;
  font-weight: 600;
  height: 34px;
}

.back {
  font-size: 22px;
  cursor: pointer;
  line-height: 1;
  width: 28px;
}

.m-actions {
  cursor: pointer;
}

.logout {
  font-size: 12px;
  font-weight: 500;
  color: #fff;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 999px;
  padding: 3px 10px;
  cursor: pointer;
}

.seg {
  display: flex;
  background: rgba(255, 255, 255, 0.16);
  border-radius: 999px;
  padding: 3px;
  margin-top: 10px;
}

.seg button {
  flex: 1;
  border: none;
  background: transparent;
  color: #d7e3ff;
  font-size: 12.5px;
  padding: 7px 0;
  border-radius: 999px;
  cursor: pointer;
  font-family: inherit;
}

.seg button.on {
  background: #fff;
  color: #1d47c4;
  font-weight: 600;
}

.m-body {
  flex: 1;
  overflow-y: auto;
  padding: 14px;
}

.hero {
  background: linear-gradient(135deg, #ffffff, #f2f7ff);
  border-radius: 16px;
  padding: 14px;
  border: 1px solid #e5edfb;
}

.hero-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.hero-avatar {
  width: 42px;
  height: 42px;
  border-radius: 13px;
  background: linear-gradient(135deg, #4f8bff, #2f62f0);
  color: #fff;
  font-weight: 700;
  display: grid;
  place-items: center;
  font-size: 17px;
}

.hero-top strong {
  display: block;
  font-size: 15px;
}

.hero-top span {
  font-size: 11.5px;
  color: var(--text-sub);
}

.upload-btn {
  margin-left: auto;
  border-radius: 999px;
}

.hero-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin-top: 14px;
  background: #fff;
  border-radius: 12px;
  padding: 10px 0;
  border: 1px solid #edf2fb;
}

.hero-stats div {
  text-align: center;
  border-right: 1px solid #f0f4fb;
}

.hero-stats div:last-child {
  border-right: none;
}

.hero-stats b {
  display: block;
  font-size: 17px;
  color: #1d47c4;
}

.hero-stats span {
  font-size: 10.5px;
  color: var(--text-sub);
}

.section {
  margin-top: 16px;
}

.s-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.s-head h4 {
  margin: 0;
  font-size: 14px;
}

.s-head span {
  font-size: 11px;
  color: #94a3b8;
}

.class-scroll {
  display: flex;
  gap: 10px;
  overflow-x: auto;
  padding-bottom: 4px;
}

.class-chip {
  min-width: 158px;
  background: #fff;
  border-radius: 13px;
  padding: 11px 12px;
  border: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.class-chip strong {
  font-size: 13.5px;
}

.class-chip span {
  font-size: 11px;
  color: #2f62f0;
}

.class-chip em {
  font-style: normal;
  font-size: 10.5px;
  color: #94a3b8;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.mini-tabs {
  display: flex;
  gap: 4px;
  background: #eaeffa;
  border-radius: 999px;
  padding: 3px;
}

.mini-tabs button {
  border: none;
  background: transparent;
  font-size: 11px;
  padding: 4px 10px;
  border-radius: 999px;
  color: #5b6b88;
  cursor: pointer;
  font-family: inherit;
}

.mini-tabs button.on {
  background: #fff;
  color: var(--brand);
  font-weight: 600;
}

.work-list {
  background: #fff;
  border-radius: 14px;
  border: 1px solid var(--line);
  padding: 4px 12px;
}

.work-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid #f1f5fb;
  cursor: pointer;
}

.work-item:last-child {
  border-bottom: none;
}

.work-item img {
  width: 54px;
  height: 40px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.wi-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.wi-info strong {
  font-size: 12.5px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.wi-info span {
  font-size: 10.5px;
  color: var(--text-sub);
}

.course-line {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 9px;
  margin-bottom: 8px;
}

.cl-cover {
  width: 56px;
  height: 42px;
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
}

.cl-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cl-info {
  flex: 1;
  min-width: 0;
}

.cl-info strong {
  font-size: 12.5px;
  display: block;
}

.cl-info span {
  font-size: 10.5px;
  color: var(--text-sub);
}

.cl-bar {
  height: 4px;
  background: #eef2f9;
  border-radius: 3px;
  margin-top: 5px;
  overflow: hidden;
}

.cl-bar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #8fb1ff, #2f62f0);
}

.cl-num {
  font-size: 11px;
  color: var(--text-sub);
  flex-shrink: 0;
}

.bind-hero {
  text-align: center;
  padding: 26px 10px 18px;
}

.bind-icon {
  width: 60px;
  height: 60px;
  border-radius: 20px;
  background: linear-gradient(135deg, #eaf0ff, #d3e0ff);
  color: var(--brand);
  display: grid;
  place-items: center;
  margin: 0 auto 12px;
}

.bind-hero h3 {
  margin: 0 0 6px;
  font-size: 17px;
}

.bind-hero p {
  margin: 0;
  font-size: 12px;
  color: var(--text-sub);
}

.bind-card {
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  border: 1px solid var(--line);
}

.full {
  width: 100%;
  margin-top: 8px;
}

.parent-hero {
  background: linear-gradient(135deg, #2f62f0, #4f7eff 70%, #6d9bff);
  border-radius: 18px;
  padding: 16px;
  color: #fff;
  box-shadow: 0 10px 22px rgba(47, 98, 240, 0.28);
}

.ph-top {
  display: flex;
  align-items: center;
  gap: 11px;
}

.ph-avatar {
  width: 46px;
  height: 46px;
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.22);
  display: grid;
  place-items: center;
  font-size: 19px;
  font-weight: 700;
  flex-shrink: 0;
}

.ph-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.ph-info strong {
  font-size: 16px;
}

.ph-info span {
  font-size: 11px;
  color: #d9e5ff;
}

.ph-points {
  text-align: right;
  background: rgba(255, 255, 255, 0.16);
  border-radius: 12px;
  padding: 7px 12px;
}

.ph-points b {
  display: block;
  font-size: 19px;
}

.ph-points span {
  font-size: 10.5px;
  color: #d9e5ff;
}

.ph-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.2);
}

.ph-stats div {
  text-align: center;
}

.ph-stats b {
  display: block;
  font-size: 16px;
}

.ph-stats span {
  font-size: 10.5px;
  color: #d9e5ff;
}

.p-tabs {
  display: flex;
  background: #eaeffa;
  border-radius: 999px;
  padding: 4px;
  margin: 14px 0;
}

.p-tabs button {
  flex: 1;
  border: none;
  background: transparent;
  font-size: 12.5px;
  padding: 7px 0;
  border-radius: 999px;
  color: #5b6b88;
  cursor: pointer;
  font-family: inherit;
}

.p-tabs button.on {
  background: #fff;
  color: var(--brand);
  font-weight: 600;
  box-shadow: 0 2px 7px rgba(23, 35, 61, 0.07);
}

.p-work {
  background: #fff;
  border-radius: 14px;
  border: 1px solid var(--line);
  overflow: hidden;
  margin-bottom: 12px;
}

.pw-cover {
  position: relative;
  height: 132px;
  background: #eef2fa;
}

.pw-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.pw-play {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: #fff;
  background: rgba(12, 26, 51, 0.32);
  font-size: 26px;
}

.pw-body {
  padding: 11px 12px 12px;
}

.pw-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.pw-top strong {
  font-size: 13.5px;
}

.pw-comment {
  background: #f7f9fe;
  border-radius: 9px;
  padding: 8px 10px;
  margin-top: 8px;
}

.pc-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
}

.pc-head b {
  font-size: 12px;
}

.pc-head em {
  font-style: normal;
  color: #2f62f0;
}

.pc-head span {
  margin-left: auto;
  color: #94a3b8;
}

.pw-comment p {
  margin: 4px 0 0;
  font-size: 12px;
  line-height: 1.65;
  color: #475569;
}

.reject {
  margin: 8px 0 0;
  font-size: 11.5px;
  color: #e5484d;
  background: #fef5f5;
  border-radius: 8px;
  padding: 7px 9px;
}

.point-balance {
  background: linear-gradient(135deg, #fff8e8, #fff2cf);
  border: 1px solid #fde9b8;
  border-radius: 15px;
  padding: 16px;
  text-align: center;
  margin-bottom: 14px;
}

.point-balance span {
  font-size: 11.5px;
  color: #a16207;
}

.point-balance b {
  display: block;
  font-size: 30px;
  color: #b45309;
  margin: 4px 0;
}

.point-balance em {
  font-style: normal;
  font-size: 10.5px;
  color: #b45309;
  opacity: 0.75;
}

.log-list {
  background: #fff;
  border-radius: 14px;
  border: 1px solid var(--line);
  padding: 4px 12px;
}

.log-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid #f1f5fb;
}

.log-item:last-child {
  border-bottom: none;
}

.li-left {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.li-left strong {
  font-size: 12.5px;
}

.li-left span {
  font-size: 10.5px;
  color: var(--text-sub);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.li-change {
  font-weight: 700;
  font-size: 14px;
}

.li-change.pos {
  color: #12a56d;
}

.li-change.neg {
  color: #e5484d;
}

.prize-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.p-prize {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #fff;
  border-radius: 13px;
  border: 1px solid var(--line);
  padding: 9px;
}

.p-prize img {
  width: 58px;
  height: 58px;
  border-radius: 10px;
  object-fit: cover;
  flex-shrink: 0;
}

.pp-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.pp-info strong {
  font-size: 13px;
}

.pp-pt {
  display: flex;
  align-items: center;
  gap: 3px;
  color: #f59e0b;
  font-size: 12px;
  font-weight: 600;
}

.pp-info .muted {
  font-size: 10.5px;
}

.order-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 11px;
  padding: 9px 11px;
  margin-bottom: 8px;
}

.order-line div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.order-line strong {
  font-size: 12.5px;
}

.order-line .muted {
  font-size: 10.5px;
}

.tabbar {
  display: flex;
  border-top: 1px solid var(--line);
  background: #fff;
  padding: 6px 0 10px;
}

.tb-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  font-size: 10.5px;
  color: #94a3b8;
  cursor: pointer;
}

.tb-item.on {
  color: var(--brand);
}

.tb-item .el-icon {
  font-size: 18px;
}

.d-cover {
  width: 100%;
  max-height: 250px;
  object-fit: cover;
  border-radius: 10px;
}

.d-meta {
  display: flex;
  justify-content: space-between;
  margin: 12px 0 8px;
  font-size: 12.5px;
}

.d-desc {
  margin: 0 0 14px;
  font-size: 13px;
  line-height: 1.75;
  color: #475569;
  background: #f7f9fe;
  border-radius: 9px;
  padding: 10px 12px;
}

.d-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.d-comment {
  border-top: 1px solid var(--line);
  padding-top: 12px;
}

.redeem-box {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 14px;
}

.redeem-box img {
  width: 70px;
  height: 70px;
  border-radius: 10px;
  object-fit: cover;
}

.redeem-box strong {
  font-size: 14px;
}

.redeem-box p {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--text-sub);
}

.stat-link {
  cursor: pointer;
}

.stat-link span {
  color: #fff;
}

.course-detail {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 60vh;
  overflow-y: auto;
}

.cd-item {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: #f8fbff;
  border: 1px solid #e5edfb;
  border-radius: 12px;
}

.cd-cover {
  width: 92px;
  height: 70px;
  border-radius: 10px;
  overflow: hidden;
  flex-shrink: 0;
  background: #eef2fa;
}

.cd-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cd-body {
  flex: 1;
  min-width: 0;
}

.cd-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
}

.cd-top strong {
  font-size: 14px;
  color: #1f2d3d;
}

.cd-intro {
  margin: 6px 0;
  font-size: 12px;
  line-height: 1.6;
  color: #5b6b82;
}

.cd-bar {
  height: 6px;
  margin: 8px 0 4px;
  background: #e3ebf8;
  border-radius: 99px;
  overflow: hidden;
}

.cd-bar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #3b6fe0, #6d9bff);
  border-radius: 99px;
}

@media (max-width: 560px) {
  .mobile-page {
    padding: 0;
  }
  .phone {
    height: 100vh;
    border-radius: 0;
    box-shadow: none;
    width: 100%;
  }
}
</style>
