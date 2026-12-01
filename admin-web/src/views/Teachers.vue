<script setup>
import { ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'
import { listTeachers, saveTeacher, deleteTeacher } from '@/api'

const subjectFilter = ref('')

const columns = [
  { prop: 'name', label: '姓名', width: 110 },
  { prop: 'gender', label: '性别', width: 70, align: 'center' },
  { prop: 'subject', label: '任教学科', width: 100 },
  { prop: 'title', label: '职称', width: 100 },
  { prop: 'phone', label: '联系电话', width: 130 },
  { prop: 'courseNames', label: '任教课程', minWidth: 200 },
  { prop: 'classCount', label: '授课班级', width: 90, align: 'right' },
  { prop: 'status', label: '状态', width: 80, align: 'center', tagMap: { 1: { text: '在职', type: 'success' }, 0: { text: '离职', type: 'info' } } }
]

const fields = [
  { prop: 'name', label: '教师姓名', required: true },
  { prop: 'gender', label: '性别', type: 'select', options: [{ label: '男', value: '男' }, { label: '女', value: '女' }] },
  { prop: 'subject', label: '任教学科', required: true },
  { prop: 'title', label: '职称', placeholder: '如 小学高级 / 外聘教师' },
  { prop: 'phone', label: '联系电话' },
  { prop: 'status', label: '在职状态', type: 'switch' }
]
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>教师管理</h2>
        <p>维护课后服务授课教师档案，教师是其任教班级数据可见范围的判定依据</p>
      </div>
    </div>
    <div class="card card-pad">
      <CrudPage
        :columns="columns"
        :fields="fields"
        :list-fn="listTeachers"
        :save-fn="saveTeacher"
        :del-fn="deleteTeacher"
        :default-query="{ subject: subjectFilter }"
        keyword-placeholder="搜索姓名 / 学科 / 电话"
        create-text="新增教师"
      >
        <template #filters>
          <el-select v-model="subjectFilter" placeholder="全部学科" clearable style="width: 130px">
            <el-option v-for="s in ['语文', '数学', '美术', '体育', '信息技术', '音乐', '书法', '科学']" :key="s" :label="s" :value="s" />
          </el-select>
        </template>
        <template #cell-name="{ row }">
          <div class="flex">
            <span class="avatar">{{ row.name.slice(0, 1) }}</span>
            <strong>{{ row.name }}</strong>
          </div>
        </template>
        <template #cell-courseNames="{ row }">
          <span class="muted">{{ row.courseNames || '暂未排课' }}</span>
        </template>
      </CrudPage>
    </div>
  </div>
</template>

<style scoped>
.avatar {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: linear-gradient(135deg, #eaf0ff, #d7e3ff);
  color: #2f62f0;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 600;
}
</style>
