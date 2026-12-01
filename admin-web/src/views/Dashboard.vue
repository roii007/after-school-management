<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import StatCard from '@/components/StatCard.vue'
import LineChart from '@/components/LineChart.vue'
import DonutChart from '@/components/DonutChart.vue'
import { getDashboard, getCourseDistribution } from '@/api'

const router = useRouter()
const data = ref(null)
const distribution = ref([])

const flow = [
  { title: '作品提交', desc: '教师 / 家长端上传', icon: 'UploadFilled' },
  { title: '内容审核', desc: '通过或驳回留痕', icon: 'Finished' },
  { title: '教师点评', desc: 'A/B/C 分级反馈', icon: 'ChatLineSquare' },
  { title: '积分结算', desc: '规则自动发放', icon: 'Coin' },
  { title: '奖品兑换', desc: '线下领取核销', icon: 'Present' }
]

onMounted(async () => {
  data.value = await getDashboard()
  distribution.value = (await getCourseDistribution()).slice(0, 6)
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>工作台</h2>
        <p>教学运行概览 · 数据截止 {{ new Date().toLocaleDateString('zh-CN') }}，待审核作品 {{ data ? data.pendingCount : 0 }} 份</p>
      </div>
      <div class="flex">
        <el-button plain @click="router.push('/stats')">
          <el-icon><TrendCharts /></el-icon>查看统计
        </el-button>
        <el-button type="primary" @click="router.push('/works')">
          <el-icon><Finished /></el-icon>进入作品审核
        </el-button>
      </div>
    </div>

    <div class="flow card">
      <div v-for="(f, i) in flow" :key="i" class="flow-item">
        <div class="flow-ico"><el-icon :size="17"><component :is="f.icon" /></el-icon></div>
        <div class="flow-text">
          <strong>{{ f.title }}</strong>
          <span>{{ f.desc }}</span>
        </div>
        <el-icon v-if="i < flow.length - 1" class="flow-arrow"><DArrowRight /></el-icon>
      </div>
      <div class="flow-tag">过程性评价闭环</div>
    </div>

    <div class="stats-grid">
      <StatCard label="在校学生" :value="data ? data.studentCount : 0" unit="人" hint="覆盖 2 所学校 · 6 个班级" tone="blue" icon="User" />
      <StatCard label="开课课程" :value="data ? data.courseCount : 0" unit="门" hint="16 课时 / 门 · 全部已排课" tone="purple" icon="Notebook" />
      <StatCard
        label="待审核作品"
        :value="data ? data.pendingCount : 0"
        unit="份"
        :hint="'审核通过率 ' + (data ? data.approvedRate : 0) + '%'"
        :tone="data && data.pendingCount ? 'orange' : 'green'"
        icon="Finished"
      />
      <StatCard label="累计积分" :value="data ? data.totalPoints : 0" unit="分" :hint="'已完成兑换 ' + (data ? data.exchangeCount : 0) + ' 单'" tone="green" icon="Medal" />
    </div>

    <div class="grid-2">
      <div class="card card-pad">
        <div class="card-head">
          <div>
            <h3>近 7 日作品提交与审核</h3>
            <p>作品提交量与审核完成量对比</p>
          </div>
          <el-tag effect="plain" round>趋势</el-tag>
        </div>
        <LineChart
          v-if="data"
          :labels="data.trend.map((t) => t.label)"
          :series="[
            { name: '提交作品', color: '#2f62f0', data: data.trend.map((t) => t.submitted) },
            { name: '审核完成', color: '#12a56d', data: data.trend.map((t) => t.approved) }
          ]"
        />
      </div>

      <div class="card card-pad">
        <div class="card-head">
          <div>
            <h3>待审核作品</h3>
            <p>按提交时间排序</p>
          </div>
          <el-button link type="primary" @click="router.push('/works')">全部</el-button>
        </div>
        <div class="pending-list">
          <div v-for="w in (data ? data.pendingList : [])" :key="w.id" class="pending-item" @click="router.push('/works')">
            <div class="thumb">
              <img :src="w.cover" :alt="w.title" loading="lazy" />
              <span v-if="w.type === 'video'" class="play"><el-icon><VideoPlay /></el-icon></span>
            </div>
            <div class="p-info">
              <strong>{{ w.title }}</strong>
              <span>{{ w.studentName }} · {{ w.courseName }}</span>
              <span class="time">{{ w.submitAt }}</span>
            </div>
            <el-tag type="warning" size="small" round>待审核</el-tag>
          </div>
          <el-empty v-if="data && !data.pendingList.length" description="暂无待审核作品" :image-size="70" />
        </div>
      </div>
    </div>

    <div class="grid-3">
      <div class="card card-pad">
        <div class="card-head">
          <div><h3>课程作品分布</h3><p>按课程统计作品数量</p></div>
        </div>
        <DonutChart :data="distribution" center-label="份作品" :size="150" />
      </div>

      <div class="card card-pad">
        <div class="card-head">
          <div><h3>最新点评</h3><p>教师点评动态</p></div>
          <el-button link type="primary" @click="router.push('/comments')">更多</el-button>
        </div>
        <div class="comment-list">
          <div v-for="c in (data ? data.latestComments : [])" :key="c.id" class="comment-item">
            <div class="c-avatar">{{ c.teacherName.slice(0, 1) }}</div>
            <div class="c-body">
              <div class="c-top">
                <strong>{{ c.teacherName }}</strong>
                <el-tag size="small" :type="c.level === 'A' ? 'success' : c.level === 'B' ? 'primary' : 'warning'" round>
                  {{ c.level }} 级
                </el-tag>
                <span class="c-time">{{ c.createdAt.slice(5) }}</span>
              </div>
              <p class="c-text">{{ c.content }}</p>
              <span class="c-work">《{{ c.workTitle }}》· {{ c.studentName }}</span>
            </div>
          </div>
          <el-empty v-if="data && !data.latestComments.length" description="暂无点评" :image-size="70" />
        </div>
      </div>

      <div class="card card-pad">
        <div class="card-head">
          <div><h3>积分排行榜</h3><p>学生累计积分 Top 5</p></div>
          <el-icon class="rank-ico"><Trophy /></el-icon>
        </div>
        <div class="rank-list">
          <div v-for="r in (data ? data.ranking : [])" :key="r.rank" class="rank-item">
            <span class="rank-no" :class="'no' + r.rank">{{ r.rank }}</span>
            <div class="rank-name">
              <strong>{{ r.name }}</strong>
              <span>{{ r.className }}</span>
            </div>
            <div class="rank-bar">
              <div class="rank-fill" :style="{ width: (r.points / (data.ranking[0].points || 1)) * 100 + '%' }"></div>
            </div>
            <span class="rank-points">{{ r.points }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.flow {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 14px 18px;
  margin-bottom: 16px;
  position: relative;
  background: linear-gradient(90deg, #f7faff 0%, #ffffff 60%);
}

.flow-item {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
}

.flow-ico {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: #eaf0ff;
  color: var(--brand);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.flow-text {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
  min-width: 0;
}

.flow-text strong {
  font-size: 13px;
}

.flow-text span {
  font-size: 11px;
  color: var(--text-sub);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.flow-arrow {
  color: #c3cfe3;
  margin-left: auto;
}

.flow-tag {
  position: absolute;
  right: 16px;
  top: -10px;
  background: linear-gradient(135deg, #3f7bff, #2f62f0);
  color: #fff;
  font-size: 11px;
  padding: 3px 10px;
  border-radius: 999px;
  box-shadow: 0 6px 14px rgba(47, 98, 240, 0.3);
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 16px;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1.65fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}

.grid-3 {
  display: grid;
  grid-template-columns: 1.1fr 1.2fr 1fr;
  gap: 16px;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 14px;
}

.card-head h3 {
  margin: 0 0 4px;
  font-size: 15px;
  font-weight: 600;
}

.card-head p {
  margin: 0;
  font-size: 11.5px;
  color: var(--text-sub);
}

.pending-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.pending-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.15s ease;
}

.pending-item:hover {
  background: #f6f9ff;
}

.thumb {
  position: relative;
  width: 58px;
  height: 42px;
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
  background: #eef2fa;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.play {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  background: rgba(13, 28, 54, 0.35);
  color: #fff;
}

.p-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}

.p-info strong {
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.p-info span {
  font-size: 11.5px;
  color: var(--text-sub);
}

.time {
  color: #a8b4c9 !important;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.comment-item {
  display: flex;
  gap: 10px;
}

.c-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: #eaf0ff;
  color: var(--brand);
  display: grid;
  place-items: center;
  font-size: 12.5px;
  font-weight: 600;
  flex-shrink: 0;
}

.c-body {
  flex: 1;
  min-width: 0;
}

.c-top {
  display: flex;
  align-items: center;
  gap: 6px;
}

.c-top strong {
  font-size: 12.5px;
}

.c-time {
  margin-left: auto;
  font-size: 11px;
  color: #a8b4c9;
}

.c-text {
  margin: 4px 0 3px;
  font-size: 12.5px;
  line-height: 1.6;
  color: #475569;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.c-work {
  font-size: 11px;
  color: #94a3b8;
}

.rank-ico {
  color: #f59e0b;
  font-size: 20px;
}

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rank-no {
  width: 20px;
  height: 20px;
  border-radius: 6px;
  background: #f1f5fb;
  color: #64748b;
  font-size: 11.5px;
  font-weight: 700;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.rank-no.no1 {
  background: linear-gradient(135deg, #ffd666, #f59e0b);
  color: #fff;
}

.rank-no.no2 {
  background: linear-gradient(135deg, #cbd5e1, #94a3b8);
  color: #fff;
}

.rank-no.no3 {
  background: linear-gradient(135deg, #fbbf24, #d97706);
  color: #fff;
  opacity: 0.85;
}

.rank-name {
  width: 68px;
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  flex-shrink: 0;
}

.rank-name strong {
  font-size: 12.5px;
}

.rank-name span {
  font-size: 10.5px;
  color: var(--text-sub);
}

.rank-bar {
  flex: 1;
  height: 6px;
  background: #f1f5fb;
  border-radius: 4px;
  overflow: hidden;
}

.rank-fill {
  height: 100%;
  border-radius: 4px;
  background: linear-gradient(90deg, #8fb1ff, #2f62f0);
}

.rank-points {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--brand);
  width: 38px;
  text-align: right;
}

@media (max-width: 1280px) {
  .grid-3 {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: 1fr 1fr;
  }
  .grid-2 {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .flow {
    display: none;
  }
  .grid-3 {
    grid-template-columns: 1fr;
  }
}
</style>
