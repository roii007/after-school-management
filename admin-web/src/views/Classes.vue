<script setup>
import { computed, onMounted, ref } from 'vue'
import CrudPage from '@/components/CrudPage.vue'
import { listClasses, saveClass, deleteClass, listTeachers } from '@/api'

const teachers = ref([])
const schoolFilter = ref('')

const columns = [
  { prop: 'name', label: '班级名称', minWidth: 130 },
  { prop: 'grade', label: '年级', width: 90 },
  { prop: 'schoolName', label: '所属学校', minWidth: 130 },
  { prop: 'headTeacherName', label: '班主任', width: 100 },
  { prop: 'room', label: '教室', width: 90 },
  { prop: 'studentCount', label: '学生数', width: 84, align: 'right' },
  { prop: 'courseCount', label: '在开课程', width: 94, align: 'right' }
]

const teacherOptions = computed(() => teachers.value.map((t) => ({ label: t.name + '（' + t.subject + '）', value: t.id })))

const fields = computed(() => [
  { prop: 'name', label: '班级名称', required: true },
  { prop: 'grade', label: '年级', type: 'select', required: true,
    options: ['一年级', '二年级', '三年级', '四年级', '五年级', '六年级', '初一', '初二', '初三'].map((g) => ({ label: g, value: g })) },
  { prop: 'schoolId', label: '所属学校', type: 'select', required: true,
    options: [{ label: '阳光第一小学', value: 1 }, { label: '实验初级中学', value: 2 }] },
  { prop: 'headTeacherId', label: '班主任', type: 'select', options: teacherOptions.value },
  { prop: 'room', label: '教室', placeholder: '如 A201' },
  { prop: 'status', label: '状态', type: 'switch' }
])

onMounted(async () => {
  const res = await listTeachers({ page: 1, pageSize: 100 })
  teachers.value = res.list
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>班级管理</h2>
        <p>学校下设行政班，班级是课程排课、学生归属与教师数据权限的基本单位</p>
      </div>
    </div>
    <div class="card card-pad">
      <CrudPage
        :columns="columns"
        :fields="fields"
        :list-fn="listClasses"
        :save-fn="saveClass"
        :del-fn="deleteClass"
        :default-query="{ schoolId: schoolFilter }"
        keyword-placeholder="搜索班级 / 年级"
        create-text="新增班级"
      >
        <template #filters>
          <el-select v-model="schoolFilter" placeholder="全部学校" clearable style="width: 150px">
            <el-option label="阳光第一小学" :value="1" />
            <el-option label="实验初级中学" :value="2" />
          </el-select>
        </template>
        <template #cell-name="{ row }">
          <div class="flex">
            <span class="badge">{{ row.grade.slice(0, 2) }}</span>
            <strong>{{ row.name }}</strong>
          </div>
        </template>
      </CrudPage>
    </div>
  </div>
</template>

<style scoped>
.badge {
  background: #eaf0ff;
  color: #2f62f0;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
}
</style>
