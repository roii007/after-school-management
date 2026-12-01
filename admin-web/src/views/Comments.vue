<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listComments, deleteComment, listTemplates, saveTemplate, deleteTemplate } from '@/api'

const tab = ref('comments')
const comments = ref([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const level = ref('')
const loading = ref(false)
const templates = ref([])

const dialog = ref(false)
const form = reactive({})
const formRef = ref()

async function fetchComments() {
  loading.value = true
  try {
    const res = await listComments({ page: page.value, pageSize: 10, keyword: keyword.value, filters: { level: level.value } })
    comments.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

async function fetchTemplates() {
  templates.value = await listTemplates()
}

onMounted(() => {
  fetchComments()
  fetchTemplates()
})

async function removeComment(row) {
  await ElMessageBox.confirm('删除点评后将无法恢复，确认删除？', '提示', { type: 'warning' })
  await deleteComment(row.id)
  ElMessage.success('已删除')
  fetchComments()
}

function openCreate() {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, { name: '', level: 'B', courseCategory: '科技素养', content: '' })
  dialog.value = true
}

function openEdit(row) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, { ...row })
  dialog.value = true
}

async function saveTpl() {
  if (!form.name || !form.content) {
    ElMessage.warning('请填写模板名称与内容')
    return
  }
  await saveTemplate({ ...form })
  ElMessage.success('模板已保存')
  dialog.value = false
  fetchTemplates()
}

async function removeTpl(row) {
  await ElMessageBox.confirm('确认删除模板「' + row.name + '」？', '提示', { type: 'warning' })
  await deleteTemplate(row.id)
  ElMessage.success('已删除')
  fetchTemplates()
}

const levelMap = {
  A: { text: 'A · 优秀', type: 'success' },
  B: { text: 'B · 良好', type: 'primary' },
  C: { text: 'C · 合格', type: 'warning' }
}
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>作品点评</h2>
        <p>教师按 A / B / C 三级给出过程性反馈，点评发布即按积分规则发放奖励积分</p>
      </div>
    </div>

    <div class="card card-pad">
      <el-tabs v-model="tab">
        <el-tab-pane label="点评记录" name="comments">
          <div class="toolbar">
            <el-input v-model="keyword" placeholder="搜索点评内容 / 学生 / 作品" clearable style="width: 260px" :prefix-icon="'Search'" @keyup.enter="fetchComments" />
            <el-select v-model="level" placeholder="全部等级" clearable style="width: 130px" @change="fetchComments">
              <el-option label="A · 优秀" value="A" />
              <el-option label="B · 良好" value="B" />
              <el-option label="C · 合格" value="C" />
            </el-select>
            <div class="spacer"></div>
            <span class="muted">共 {{ total }} 条点评</span>
          </div>

          <el-table v-loading="loading" :data="comments" stripe>
            <el-table-column label="作品 / 学生" min-width="230">
              <template #default="{ row }">
                <div class="work-cell">
                  <img :src="row.workCover" alt="" class="thumb" loading="lazy" />
                  <div>
                    <strong>{{ row.workTitle }}</strong>
                    <span class="muted">{{ row.studentName }}</span>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="content" label="点评内容" min-width="320" show-overflow-tooltip />
            <el-table-column label="等级" width="110" align="center">
              <template #default="{ row }">
                <el-tag :type="levelMap[row.level].type" size="small" round effect="light">{{ levelMap[row.level].text }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="score" label="积分" width="72" align="right">
              <template #default="{ row }"><span class="score">+{{ row.score }}</span></template>
            </el-table-column>
            <el-table-column prop="teacherName" label="点评教师" width="100" />
            <el-table-column prop="createdAt" label="点评时间" width="150" />
            <el-table-column label="操作" width="80" align="right">
              <template #default="{ row }">
                <el-button link type="danger" @click="removeComment(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <span class="muted">第 {{ page }} 页</span>
            <el-pagination v-model:current-page="page" layout="prev, pager, next" :total="total" :page-size="10" background @current-change="fetchComments" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="点评模板" name="templates">
          <div class="toolbar">
            <span class="muted">沉淀常用评语，教师在小程序 / 审核页点评时可一键引用</span>
            <div class="spacer"></div>
            <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新增模板</el-button>
          </div>
          <div class="tpl-grid">
            <div v-for="t in templates" :key="t.id" class="tpl-card">
              <div class="tpl-head">
                <strong>{{ t.name }}</strong>
                <el-tag :type="levelMap[t.level].type" size="small" round>{{ t.level }} 级</el-tag>
              </div>
              <p>{{ t.content }}</p>
              <div class="tpl-foot">
                <span class="muted">{{ t.courseCategory }} · 已使用 {{ t.useCount }} 次</span>
                <div>
                  <el-button link type="primary" @click="openEdit(t)">编辑</el-button>
                  <el-button link type="danger" @click="removeTpl(t)">删除</el-button>
                </div>
              </div>
            </div>
          </div>
          <el-empty v-if="!templates.length" description="暂无模板" />
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑模板' : '新增模板'" width="560px">
      <el-form ref="formRef" :model="form" label-position="top">
        <el-row :gutter="14">
          <el-col :span="14">
            <el-form-item label="模板名称"><el-input v-model="form.name" placeholder="如 编程作品 · 优秀" /></el-form-item>
          </el-col>
          <el-col :span="10">
            <el-form-item label="点评等级">
              <el-select v-model="form.level" style="width: 100%">
                <el-option label="A · 优秀" value="A" />
                <el-option label="B · 良好" value="B" />
                <el-option label="C · 合格" value="C" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="适用课程类别">
          <el-select v-model="form.courseCategory" style="width: 100%">
            <el-option v-for="c in ['科技素养', '艺术审美', '体育健康', '人文阅读']" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="评语内容">
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="填写可复用的评语" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="saveTpl">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.work-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.work-cell div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.work-cell strong {
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.thumb {
  width: 46px;
  height: 34px;
  border-radius: 6px;
  object-fit: cover;
  flex-shrink: 0;
}

.score {
  color: #12a56d;
  font-weight: 600;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}

.tpl-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(290px, 1fr));
  gap: 14px;
}

.tpl-card {
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 14px;
  transition: all 0.16s ease;
}

.tpl-card:hover {
  border-color: #c9d8ff;
  box-shadow: 0 8px 20px rgba(23, 35, 61, 0.06);
}

.tpl-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.tpl-head strong {
  font-size: 13.5px;
}

.tpl-card p {
  margin: 0 0 12px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #475569;
  height: 62px;
  overflow: hidden;
}

.tpl-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-top: 1px dashed #eef2f9;
  padding-top: 8px;
}
</style>
