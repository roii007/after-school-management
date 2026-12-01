<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import StatCard from '@/components/StatCard.vue'
import BarChart from '@/components/BarChart.vue'
import DonutChart from '@/components/DonutChart.vue'
import LineChart from '@/components/LineChart.vue'
import { getStatsSummary, getCourseDistribution, getClassActivity, getTeacherWorkload, getDashboard } from '@/api'

const summary = ref(null)
const distribution = ref([])
const classRows = ref([])
const teacherRows = ref([])
const trend = ref([])
const range = ref('term')

const filteredClasses = computed(() => {
  if (range.value === 'active') return classRows.value.filter((c) => c.activeRate >= 50)
  return classRows.value
})

onMounted(async () => {
  const [s, d, c, t, dash] = await Promise.all([
    getStatsSummary(),
    getCourseDistribution(),
    getClassActivity(),
    getTeacherWorkload(),
    getDashboard()
  ])
  summary.value = s
  distribution.value = d
  classRows.value = c
  teacherRows.value = t
  trend.value = dash.trend
})

function exportCsv() {
  const header = '班级,学生数,作品数,活跃率(%),点评数\n'
  const body = classRows.value.map((c) => [c.name, c.studentCount, c.workCount, c.activeRate, c.commentCount].join(',')).join('\n')
  const blob = new Blob(['\ufeff' + header + body], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = '班级活跃度统计.csv'
  a.click()
  URL.revokeObjectURL(a.href)
  ElMessage.success('已导出统计报表')
}

const teacherMax = computed(() => Math.max(...teacherRows.value.map((t) => t.auditCount + t.commentCount), 1))
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>数据统计</h2>
        <p>围绕课程作品分布、班级活跃度与教师工作量，量化课后服务过程性评价的开展情况</p>
      </div>
      <div class="flex">
        <el-radio-group v-model="range" size="small">
          <el-radio-button value="term">全学期</el-radio-button>
          <el-radio-button value="active">仅活跃班级</el-radio-button>
        </el-radio-group>
        <el-button type="primary" plain @click="exportCsv"><el-icon><Download /></el-icon>导出班级报表</el-button>
      </div>
    </div>

    <div class="stats-grid">
      <StatCard label="作品总量" :value="summary ? summary.totalWorks : 0" unit="份" :hint="'近 7 日新增 ' + (summary ? summary.weekWorks : 0) + ' 份'" tone="blue" icon="Picture" />
      <StatCard label="审核通过率" :value="summary ? Math.round((summary.approved / summary.totalWorks) * 100) : 0" unit="%" :hint="'通过 ' + (summary ? summary.approved : 0) + ' 份 · 待审 ' + (summary ? summary.pending : 0) + ' 份'" tone="green" icon="CircleCheck" />
      <StatCard label="点评总量" :value="summary ? summary.totalComments : 0" unit="条" :hint="'平均作品得分 ' + (summary ? summary.avgScore : 0) + ' 分'" tone="purple" icon="ChatLineSquare" />
      <StatCard label="积分发放" :value="summary ? summary.totalPoints : 0" unit="分" :hint="'累计兑换消耗 ' + (summary ? summary.exchangePoints : 0) + ' 分'" tone="orange" icon="Medal" />
    </div>

    <div class="grid-2">
      <div class="card card-pad">
        <div class="card-head">
          <div><h3>作品提交与审核趋势</h3><p>近 7 日过程性数据</p></div>
        </div>
        <LineChart
          :labels="trend.map((t) => t.label)"
          :series="[
            { name: '作品提交', color: '#2f62f0', data: trend.map((t) => t.submitted) },
            { name: '审核完成', color: '#12a56d', data: trend.map((t) => t.approved) }
          ]"
        />
      </div>
      <div class="card card-pad">
        <div class="card-head">
          <div><h3>课程作品分布</h3><p>按课程统计作品提交量</p></div>
        </div>
        <DonutChart :data="distribution" center-label="作品" :size="150" />
      </div>
    </div>

    <div class="card card-pad" style="margin-bottom: 16px">
      <div class="card-head">
        <div><h3>班级活跃度</h3><p>活跃率 = 有作品提交的学生数 / 班级学生数</p></div>
        <el-tag effect="plain" round>{{ filteredClasses.length }} 个班级</el-tag>
      </div>
      <el-table :data="filteredClasses" stripe>
        <el-table-column prop="name" label="班级" min-width="130" />
        <el-table-column prop="studentCount" label="学生数" width="90" align="right" />
        <el-table-column prop="workCount" label="作品数" width="90" align="right" />
        <el-table-column prop="commentCount" label="点评数" width="90" align="right" />
        <el-table-column label="活跃率" min-width="220">
          <template #default="{ row }">
            <div class="rate">
              <div class="track"><i :style="{ width: row.activeRate + '%' }" :class="{ low: row.activeRate < 40 }"></i></div>
              <span>{{ row.activeRate }}%</span>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="grid-2">
      <div class="card card-pad">
        <div class="card-head">
          <div><h3>教师工作量</h3><p>课程数 / 授课班级 / 已完成课时</p></div>
        </div>
        <el-table :data="teacherRows" size="small">
          <el-table-column prop="name" label="教师" width="80" />
          <el-table-column prop="subject" label="学科" width="90" />
          <el-table-column prop="courseCount" label="课程" width="60" align="right" />
          <el-table-column prop="classCount" label="班级" width="60" align="right" />
          <el-table-column prop="lessonCount" label="课时" width="60" align="right" />
          <el-table-column label="审核 / 点评" min-width="150">
            <template #default="{ row }">
              <div class="wl">
                <div class="wl-bar"><i :style="{ width: ((row.auditCount + row.commentCount) / teacherMax) * 100 + '%' }"></i></div>
                <span>{{ row.auditCount }} / {{ row.commentCount }}</span>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card card-pad">
        <div class="card-head">
          <div><h3>课程审核完成度</h3><p>各课程已通过作品数量</p></div>
        </div>
        <BarChart :data="distribution.map((d) => ({ label: d.name.slice(0, 6), value: d.approved }))" :height="210" color="#12a56d" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 16px;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1.3fr 1fr;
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
}

.card-head p {
  margin: 0;
  font-size: 11.5px;
  color: var(--text-sub);
}

.rate {
  display: flex;
  align-items: center;
  gap: 10px;
}

.track {
  flex: 1;
  height: 7px;
  border-radius: 4px;
  background: #eef2f9;
  overflow: hidden;
}

.track i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #6fe0b4, #12a56d);
  border-radius: 4px;
}

.track i.low {
  background: linear-gradient(90deg, #ffd48a, #f59e0b);
}

.rate span {
  font-size: 12px;
  color: var(--text-sub);
  width: 40px;
  text-align: right;
}

.wl {
  display: flex;
  align-items: center;
  gap: 8px;
}

.wl-bar {
  flex: 1;
  height: 6px;
  background: #eef2f9;
  border-radius: 4px;
  overflow: hidden;
}

.wl-bar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #9dbcff, #2f62f0);
}

.wl span {
  font-size: 11.5px;
  color: var(--text-sub);
  white-space: nowrap;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: 1fr 1fr;
  }
  .grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>
