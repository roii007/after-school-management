<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const props = defineProps({
  columns: { type: Array, required: true },
  fields: { type: Array, default: () => [] },
  listFn: { type: Function, required: true },
  saveFn: { type: Function, default: null },
  delFn: { type: Function, default: null },
  keywordPlaceholder: { type: String, default: '输入关键词搜索' },
  defaultQuery: { type: Object, default: () => ({}) },
  selectable: { type: Boolean, default: false },
  showActions: { type: Boolean, default: true },
  addable: { type: Boolean, default: true },
  editable: { type: Boolean, default: true },
  deletable: { type: Boolean, default: true },
  pageSize: { type: Number, default: 10 },
  dialogWidth: { type: String, default: '640px' },
  createText: { type: String, default: '新增' },
  rowKey: { type: String, default: 'id' }
})

const emit = defineEmits(['selection-change', 'saved', 'row-click'])

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const keyword = ref('')
const page = ref(1)
const size = ref(props.pageSize)
const query = reactive({ ...props.defaultQuery })
const selection = ref([])

const dialogVisible = ref(false)
const dialogTitle = ref('新增')
const saving = ref(false)
const formRef = ref()
const form = reactive({})

const resolvedFields = computed(() =>
  props.fields.map((f) => ({
    ...f,
    options: typeof f.options === 'function' ? f.options() : f.options
  }))
)

const rules = computed(() => {
  const r = {}
  props.fields.forEach((f) => {
    if (f.required) {
      r[f.prop] = [{ required: true, message: '请填写' + f.label, trigger: f.type === 'select' ? 'change' : 'blur' }]
    }
  })
  return r
})

async function fetchData() {
  loading.value = true
  try {
    const res = await props.listFn({
      page: page.value,
      pageSize: size.value,
      keyword: keyword.value,
      filters: { ...query }
    })
    rows.value = res.list || []
    total.value = res.total || 0
  } catch (e) {
    ElMessage.error(e.message || '数据加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  fetchData()
}

function resetQuery() {
  keyword.value = ''
  Object.keys(query).forEach((k) => {
    query[k] = ''
  })
  page.value = 1
  fetchData()
}

function openCreate() {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, { status: 1 })
  props.fields.forEach((f) => {
    if (form[f.prop] === undefined) {
      if (f.type === 'number') form[f.prop] = f.default !== undefined ? f.default : 0
      else if (f.type === 'switch') form[f.prop] = f.default !== undefined ? f.default : 1
      else form[f.prop] = f.default !== undefined ? f.default : ''
    }
  })
  dialogTitle.value = '新增' + props.createText.replace('新增', '')
  dialogVisible.value = true
}

function openEdit(row) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, JSON.parse(JSON.stringify(row)))
  dialogTitle.value = '编辑'
  dialogVisible.value = true
}

async function submit() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      await props.saveFn({ ...form })
      ElMessage.success('保存成功')
      dialogVisible.value = false
      fetchData()
      emit('saved')
    } catch (e) {
      ElMessage.error(e.message || '保存失败')
    } finally {
      saving.value = false
    }
  })
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除「' + (row.name || row.title || row.username || '该记录') + '」吗？删除后不可恢复。', '删除确认', {
    type: 'warning',
    confirmButtonText: '确认删除',
    cancelButtonText: '取消'
  })
  try {
    await props.delFn(row.id)
    ElMessage.success('删除成功')
    fetchData()
  } catch (e) {
    ElMessage.error(e.message || '删除失败')
  }
}

function onSelectionChange(val) {
  selection.value = val
  emit('selection-change', val)
}

function tagType(map, value) {
  return (map[value] && map[value].type) || 'info'
}
function tagText(map, value) {
  return (map[value] && map[value].text) || value
}

watch(
  () => props.defaultQuery,
  (val) => {
    Object.assign(query, val)
  },
  { deep: true }
)

watch(
  query,
  () => {
    page.value = 1
    fetchData()
  },
  { deep: true }
)

onMounted(fetchData)

defineExpose({ refresh: fetchData, selection })
</script>

<template>
  <div class="crud">
    <div class="toolbar">
      <el-input
        v-model="keyword"
        :placeholder="keywordPlaceholder"
        clearable
        style="width: 240px"
        :prefix-icon="'Search'"
        @keyup.enter="search"
        @clear="search"
      />
      <slot name="filters" :query="query" />
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button text @click="resetQuery">重置</el-button>
      <div class="spacer"></div>
      <slot name="toolbar" :refresh="fetchData" />
      <el-button v-if="addable && saveFn" type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>{{ createText }}
      </el-button>
    </div>

    <el-table
      v-loading="loading"
      :data="rows"
      :row-key="rowKey"
      stripe
      style="width: 100%"
      @selection-change="onSelectionChange"
      @row-click="(row) => emit('row-click', row)"
    >
      <el-table-column v-if="selectable" type="selection" width="44" />
      <el-table-column
        v-for="col in columns"
        :key="col.prop"
        :prop="col.prop"
        :label="col.label"
        :width="col.width"
        :min-width="col.minWidth"
        :align="col.align || 'left'"
        :fixed="col.fixed"
        :show-overflow-tooltip="col.showOverflowTooltip !== false"
      >
        <template #default="{ row }">
          <slot v-if="$slots['cell-' + col.prop]" :name="'cell-' + col.prop" :row="row" :value="row[col.prop]" />
          <el-tag v-else-if="col.tagMap" :type="tagType(col.tagMap, row[col.prop])" effect="light" round size="small">
            {{ tagText(col.tagMap, row[col.prop]) }}
          </el-tag>
          <span v-else-if="col.formatter">{{ col.formatter(row) }}</span>
          <span v-else>{{ row[col.prop] === null || row[col.prop] === undefined || row[col.prop] === '' ? '—' : row[col.prop] }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="showActions && (editable || deletable)" label="操作" :width="editable && deletable ? 132 : 96" fixed="right" align="right">
        <template #default="{ row }">
          <slot name="rowActions" :row="row" :refresh="fetchData" />
          <el-button v-if="editable && saveFn" link type="primary" @click.stop="openEdit(row)">编辑</el-button>
          <el-button v-if="deletable && delFn" link type="danger" @click.stop="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <div class="empty">
          <el-icon :size="26"><Files /></el-icon>
          <p>暂无数据</p>
        </div>
      </template>
    </el-table>

    <div class="pager">
      <span class="total">共 {{ total }} 条记录</span>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :page-sizes="[10, 20, 50]"
        layout="sizes, prev, pager, next, jumper"
        :total="total"
        background
        @current-change="fetchData"
        @size-change="search"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" :width="dialogWidth" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-row :gutter="16">
          <el-col v-for="f in resolvedFields" :key="f.prop" :span="f.span || 12">
            <el-form-item :label="f.label" :prop="f.prop">
              <el-input
                v-if="!f.type || f.type === 'input'"
                v-model="form[f.prop]"
                :placeholder="f.placeholder || '请输入' + f.label"
                :disabled="f.disabled"
              />
              <el-input
                v-else-if="f.type === 'password'"
                v-model="form[f.prop]"
                type="password"
                show-password
                :placeholder="f.placeholder || '请输入' + f.label"
              />
              <el-input
                v-else-if="f.type === 'textarea'"
                v-model="form[f.prop]"
                type="textarea"
                :rows="3"
                :placeholder="f.placeholder || '请输入' + f.label"
              />
              <el-input-number
                v-else-if="f.type === 'number'"
                v-model="form[f.prop]"
                :min="f.min === undefined ? 0 : f.min"
                :max="f.max"
                style="width: 100%"
                controls-position="right"
              />
              <el-select
                v-else-if="f.type === 'select'"
                v-model="form[f.prop]"
                :placeholder="f.placeholder || '请选择' + f.label"
                :multiple="f.multiple"
                filterable
                clearable
                style="width: 100%"
              >
                <el-option v-for="o in f.options || []" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
              <el-date-picker
                v-else-if="f.type === 'date'"
                v-model="form[f.prop]"
                type="date"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                :placeholder="'选择' + f.label"
              />
              <el-switch
                v-else-if="f.type === 'switch'"
                v-model="form[f.prop]"
                :active-value="1"
                :inactive-value="0"
                :active-text="f.activeText || '启用'"
                :inactive-text="f.inactiveText || '停用'"
              />
              <div v-else-if="f.type === 'image'" class="img-field">
                <el-input v-model="form[f.prop]" placeholder="图片地址" />
                <img v-if="form[f.prop]" :src="form[f.prop]" alt="" />
              </div>
              <div v-if="f.tips" class="field-tips">{{ f.tips }}</div>
              <slot v-if="$slots['field-' + f.prop]" :name="'field-' + f.prop" :form="form" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
  flex-wrap: wrap;
  gap: 10px;
}

.total {
  font-size: 12.5px;
  color: var(--text-sub);
}

.empty {
  padding: 26px 0;
  color: #94a3b8;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.empty p {
  margin: 0;
  font-size: 12.5px;
}

.field-tips {
  font-size: 11.5px;
  color: #94a3b8;
  line-height: 1.5;
  margin-top: 2px;
}

.img-field {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.img-field img {
  width: 100%;
  height: 110px;
  object-fit: cover;
  border-radius: 8px;
  border: 1px solid var(--line);
}
</style>
