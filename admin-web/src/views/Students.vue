<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import CrudPage from '@/components/CrudPage.vue'
import { listStudents, saveStudent, deleteStudent, importStudents, transferStudents, listClasses } from '@/api'

const crudRef = ref()
const classes = ref([])
const selection = ref([])
const importVisible = ref(false)
const transferVisible = ref(false)
const importText = ref('')
const targetClassId = ref(null)
const importing = ref(false)

const schoolFilter = ref('')
const classFilter = ref('')

const classOptions = computed(() => classes.value.map((c) => ({ label: c.name, value: c.id })))

const columns = [
  { prop: 'no', label: '学号', width: 110 },
  { prop: 'name', label: '姓名', width: 90 },
  { prop: 'gender', label: '性别', width: 62, align: 'center' },
  { prop: 'className', label: '所在班级', minWidth: 110 },
  { prop: 'schoolName', label: '学校', minWidth: 120 },
  { prop: 'guardian', label: '监护人', width: 88 },
  { prop: 'phone', label: '联系电话', width: 120 },
  { prop: 'bindStatus', label: '家长绑定', width: 94, align: 'center',
    tagMap: { 已绑定: { text: '已绑定', type: 'success' }, 未绑定: { text: '未绑定', type: 'info' } } },
  { prop: 'points', label: '积分', width: 74, align: 'right' }
]

const fields = computed(() => [
  { prop: 'name', label: '学生姓名', required: true },
  { prop: 'no', label: '学号', placeholder: '留空自动生成', tips: '与家长绑定时使用，请保持唯一' },
  { prop: 'gender', label: '性别', type: 'select', options: [{ label: '男', value: '男' }, { label: '女', value: '女' }], required: true },
  { prop: 'classId', label: '所在班级', type: 'select', options: classOptions.value, required: true },
  { prop: 'guardian', label: '监护人' },
  { prop: 'phone', label: '联系电话' },
  { prop: 'bindStatus', label: '家长绑定状态', type: 'select', options: [{ label: '已绑定', value: '已绑定' }, { label: '未绑定', value: '未绑定' }] }
])

const query = computed(() => ({ classId: classFilter.value }))

onMounted(async () => {
  const res = await listClasses({ page: 1, pageSize: 100 })
  classes.value = res.list
})

function onSelection(val) {
  selection.value = val
}

function downloadTemplate() {
  const content = '姓名,班级,性别,监护人,联系电话\n陈子涵,三年级1班,女,陈先生,13800001111\n林一一,三年级1班,男,林女士,13800002222\n'
  const blob = new Blob(['\ufeff' + content], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = '学生导入模板.csv'
  a.click()
  URL.revokeObjectURL(a.href)
}

async function doImport() {
  const rows = importText.value
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean)
    .map((line) => {
      const cols = line.split(/[,，\t|]/).map((x) => x.trim())
      return { name: cols[0], className: cols[1], gender: cols[2], guardian: cols[3], phone: cols[4] }
    })
  if (!rows.length) {
    ElMessage.warning('请至少填写一行学生数据')
    return
  }
  importing.value = true
  try {
    const res = await importStudents(rows)
    ElMessage.success('导入完成：成功 ' + res.success + ' 条，失败 ' + res.failed + ' 条')
    importVisible.value = false
    importText.value = ''
    crudRef.value.refresh()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    importing.value = false
  }
}

async function doTransfer() {
  if (!targetClassId.value) {
    ElMessage.warning('请选择目标班级')
    return
  }
  await transferStudents(selection.value.map((s) => s.id), targetClassId.value)
  ElMessage.success('已将 ' + selection.value.length + ' 名学生调班')
  transferVisible.value = false
  targetClassId.value = null
  crudRef.value.refresh()
}
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>学生管理</h2>
        <p>维护学籍档案，支持 Excel / CSV 批量导入、跨班调动与家长绑定状态跟踪</p>
      </div>
      <div class="flex">
        <el-button plain @click="downloadTemplate">下载导入模板</el-button>
        <el-button plain :disabled="!selection.length" @click="transferVisible = true">
          批量调班{{ selection.length ? '（' + selection.length + '）' : '' }}
        </el-button>
        <el-button type="primary" plain @click="importVisible = true">
          <el-icon><Upload /></el-icon>批量导入
        </el-button>
      </div>
    </div>

    <div class="card card-pad">
      <CrudPage
        ref="crudRef"
        :columns="columns"
        :fields="fields"
        :list-fn="listStudents"
        :save-fn="saveStudent"
        :del-fn="deleteStudent"
        :default-query="query"
        keyword-placeholder="搜索姓名 / 学号 / 监护人"
        selectable
        create-text="新增学生"
        @selection-change="onSelection"
      >
        <template #filters>
          <el-select v-model="classFilter" placeholder="全部班级" clearable style="width: 150px" @change="crudRef.refresh()">
            <el-option v-for="c in classes" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </template>
        <template #cell-points="{ row }">
          <span class="points">{{ row.points }}</span>
        </template>
        <template #cell-name="{ row }">
          <div class="name-cell">
            <span class="avatar" :class="row.gender === '女' ? 'f' : 'm'">{{ row.name.slice(0, 1) }}</span>
            <strong>{{ row.name }}</strong>
          </div>
        </template>
      </CrudPage>
    </div>

    <el-dialog v-model="importVisible" title="批量导入学生" width="620px">
      <el-alert type="info" :closable="false" show-icon style="margin-bottom: 14px">
        每行一条记录，使用逗号分隔：<b>姓名, 班级, 性别, 监护人, 联系电话</b>。班级名称需与系统内完全一致。
      </el-alert>
      <el-input v-model="importText" type="textarea" :rows="9" placeholder="陈子涵,三年级1班,女,陈先生,13800001111&#10;林一一,三年级1班,男,林女士,13800002222" />
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" @click="doImport">开始导入</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="transferVisible" title="批量调班" width="440px">
      <p class="muted" style="margin-top: 0">已选择 {{ selection.length }} 名学生，调动后其课程与作品记录保持不变。</p>
      <el-select v-model="targetClassId" placeholder="选择目标班级" style="width: 100%">
        <el-option v-for="c in classes" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button type="primary" @click="doTransfer">确认调班</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.name-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.avatar {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 11.5px;
  font-weight: 600;
  flex-shrink: 0;
}

.avatar.f {
  background: #ffe9f1;
  color: #e5487d;
}

.avatar.m {
  background: #e7f0ff;
  color: #2f62f0;
}

.points {
  font-weight: 600;
  color: #f59e0b;
}
</style>
