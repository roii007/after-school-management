<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listPointRules, savePointRule, listPointLogs } from '@/api'

const tab = ref('rules')
const rules = ref([])
const logs = ref([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const typeFilter = ref('')
const loading = ref(false)

const dialog = ref(false)
const form = reactive({})
const rulesDialog = ref(false)

async function fetchRules() {
  rules.value = await listPointRules()
}

async function fetchLogs() {
  loading.value = true
  try {
    const res = await listPointLogs({ page: page.value, pageSize: 12, keyword: keyword.value, filters: { type: typeFilter.value } })
    logs.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchRules()
  fetchLogs()
})

async function toggleRule(row) {
  await savePointRule({ id: row.id, enabled: row.enabled })
  ElMessage.success(row.enabled ? '规则已启用' : '规则已停用')
}

function openEdit(row) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, { ...row })
  dialog.value = true
}

function openCreate() {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, { name: '', event: '', points: 5, period: '每次', enabled: 1, remark: '' })
  dialog.value = true
}

async function saveRule() {
  if (!form.name || !form.event) {
    ElMessage.warning('请填写规则名称与事件编码')
    return
  }
  await savePointRule({ ...form })
  ElMessage.success('规则已保存')
  dialog.value = false
  fetchRules()
}

function exportLogs() {
  const header = '学生,变动积分,类型,说明,余额,时间\n'
  const body = logs.value.map((l) => [l.studentName, l.change, l.type, l.reason, l.balance, l.createdAt].join(',')).join('\n')
  const blob = new Blob(['\ufeff' + header + body], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = '积分流水.csv'
  a.click()
  URL.revokeObjectURL(a.href)
}

const types = ['作品审核通过', '教师点评 A 级', '教师点评 B 级', '教师点评 C 级', '积分兑换']
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>积分管理</h2>
        <p>积分规则驱动「审核通过 / 点评分级」自动计分，所有变动写入积分流水，学生端实时可查</p>
      </div>
    </div>

    <div class="card card-pad">
      <el-tabs v-model="tab">
        <el-tab-pane label="积分规则" name="rules">
          <div class="toolbar">
            <el-alert type="info" :closable="false" show-icon style="flex: 1; padding: 6px 12px">
              修改规则仅影响后续产生的积分，历史流水保持不变，保证过程性评价可追溯。
            </el-alert>
            <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新增规则</el-button>
          </div>
          <el-table :data="rules" stripe>
            <el-table-column prop="name" label="规则名称" min-width="170" />
            <el-table-column prop="event" label="事件编码" width="170">
              <template #default="{ row }"><span class="mono">{{ row.event }}</span></template>
            </el-table-column>
            <el-table-column label="积分值" width="110" align="right">
              <template #default="{ row }">
                <span class="pts" :class="row.points >= 0 ? 'pos' : 'neg'">{{ row.points > 0 ? '+' : '' }}{{ row.points }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="period" label="发放周期" width="110" />
            <el-table-column prop="remark" label="说明" min-width="200" show-overflow-tooltip />
            <el-table-column label="启用" width="90" align="center">
              <template #default="{ row }">
                <el-switch v-model="row.enabled" :active-value="1" :inactive-value="0" @change="toggleRule(row)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="right">
              <template #default="{ row }"><el-button link type="primary" @click="openEdit(row)">编辑</el-button></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="积分流水" name="logs">
          <div class="toolbar">
            <el-input v-model="keyword" placeholder="搜索学生 / 说明" clearable style="width: 240px" :prefix-icon="'Search'" @keyup.enter="fetchLogs" />
            <el-select v-model="typeFilter" placeholder="全部类型" clearable style="width: 170px" @change="fetchLogs">
              <el-option v-for="t in types" :key="t" :label="t" :value="t" />
            </el-select>
            <div class="spacer"></div>
            <el-button plain @click="exportLogs"><el-icon><Download /></el-icon>导出当前页</el-button>
          </div>
          <el-table v-loading="loading" :data="logs" stripe>
            <el-table-column prop="studentName" label="学生" width="110" />
            <el-table-column label="变动" width="90" align="right">
              <template #default="{ row }">
                <span class="pts" :class="row.change >= 0 ? 'pos' : 'neg'">{{ row.change > 0 ? '+' : '' }}{{ row.change }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="type" label="类型" width="150" />
            <el-table-column prop="reason" label="说明" min-width="260" show-overflow-tooltip />
            <el-table-column prop="balance" label="结余积分" width="100" align="right" />
            <el-table-column prop="operator" label="操作人" width="90" />
            <el-table-column prop="createdAt" label="时间" width="150" />
          </el-table>
          <div class="pager">
            <span class="muted">共 {{ total }} 条流水</span>
            <el-pagination v-model:current-page="page" layout="prev, pager, next" :total="total" :page-size="12" background @current-change="fetchLogs" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑积分规则' : '新增积分规则'" width="560px">
      <el-form :model="form" label-position="top">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="规则名称"><el-input v-model="form.name" placeholder="如 作品审核通过" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="事件编码"><el-input v-model="form.event" placeholder="如 WORK_APPROVED" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="积分值（可为负）">
              <el-input-number v-model="form.points" :min="-100" :max="200" style="width: 100%" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发放周期">
              <el-select v-model="form.period" style="width: 100%">
                <el-option label="每次" value="每次" />
                <el-option label="每日一次" value="每日一次" />
                <el-option label="每学期一次" value="每学期一次" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="说明"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="saveRule">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.pts {
  font-weight: 600;
  font-family: 'JetBrains Mono', Consolas, monospace;
}

.pts.pos {
  color: #12a56d;
}

.pts.neg {
  color: #e5484d;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}
</style>
