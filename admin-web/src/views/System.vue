<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listUsers, saveUser, deleteUser, listRoles, saveRole, getPermTree,
  listDicts, saveDict, deleteDict, listOpLogs, listLoginLogs, listBindLogs
} from '@/api'

const tab = ref('users')
const logTab = ref('op')

const users = ref([])
const userTotal = ref(0)
const userPage = ref(1)
const keyword = ref('')
const roles = ref([])
const permTree = ref([])
const dicts = ref([])
const opLogs = ref([])
const loginLogs = ref([])
const bindLogs = ref([])

const userDialog = ref(false)
const userForm = reactive({})
const roleDialog = ref(false)
const roleForm = reactive({})
const dictDialog = ref(false)
const dictForm = reactive({ items: [] })
const treeRef = ref()
const loading = ref(false)

const permissionLabels = computed(() => {
  const map = {}
  permTree.value.forEach((r) => {
    map[r.id] = r.name
    ;(r.children || []).forEach((c) => (map[c.id] = r.name + ' / ' + c.name))
  })
  return map
})

async function fetchUsers() {
  loading.value = true
  try {
    const res = await listUsers({ page: userPage.value, pageSize: 10, keyword: keyword.value })
    users.value = res.list
    userTotal.value = res.total
  } finally {
    loading.value = false
  }
}

async function fetchAll() {
  const [r, p, d, o, l, b] = await Promise.all([
    listRoles(), getPermTree(), listDicts(),
    listOpLogs({ page: 1, pageSize: 20 }), listLoginLogs({ page: 1, pageSize: 20 }), listBindLogs({ page: 1, pageSize: 20 })
  ])
  roles.value = r
  permTree.value = p
  dicts.value = d
  opLogs.value = o.list
  loginLogs.value = l.list
  bindLogs.value = b.list
}

onMounted(() => {
  fetchUsers()
  fetchAll()
})

/* 用户 */
function openUser(row) {
  Object.keys(userForm).forEach((k) => delete userForm[k])
  Object.assign(userForm, row ? { ...row } : { username: '', name: '', roleCode: 'teacher', schoolId: 1, phone: '', status: 1 })
  userDialog.value = true
}

async function saveUserItem() {
  if (!userForm.username || !userForm.name) {
    ElMessage.warning('请填写账号与姓名')
    return
  }
  await saveUser({ ...userForm })
  ElMessage.success('用户已保存')
  userDialog.value = false
  fetchUsers()
}

async function removeUser(row) {
  await ElMessageBox.confirm('确认删除账号「' + row.username + '」？', '删除确认', { type: 'warning' })
  try {
    await deleteUser(row.id)
    ElMessage.success('已删除')
    fetchUsers()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function toggleUser(row) {
  await saveUser({ id: row.id, status: row.status })
  ElMessage.success(row.status ? '账号已启用' : '账号已停用')
}

/* 角色 */
function openRole(row) {
  Object.keys(roleForm).forEach((k) => delete roleForm[k])
  Object.assign(roleForm, row ? { ...row } : { name: '', code: '', description: '', permIds: [] })
  roleDialog.value = true
  setTimeout(() => {
    if (treeRef.value) treeRef.value.setCheckedKeys(roleForm.permIds || [])
  }, 50)
}

async function saveRoleItem() {
  if (!roleForm.name || !roleForm.code) {
    ElMessage.warning('请填写角色名称与编码')
    return
  }
  const checked = treeRef.value ? treeRef.value.getCheckedKeys() : []
  const half = treeRef.value ? treeRef.value.getHalfCheckedKeys() : []
  roleForm.permIds = [...new Set([...checked, ...half])]
  await saveRole({ ...roleForm })
  ElMessage.success('角色权限已保存')
  roleDialog.value = false
  fetchAll()
}

/* 字典 */
function openDict(row) {
  Object.keys(dictForm).forEach((k) => delete dictForm[k])
  Object.assign(dictForm, row ? JSON.parse(JSON.stringify(row)) : { code: '', name: '', items: [] })
  dictDialog.value = true
}

function addDictItem() {
  if (!dictForm.items) dictForm.items = []
  dictForm.items.push({ label: '', value: '', sort: dictForm.items.length + 1 })
}

function removeDictItem(i) {
  dictForm.items.splice(i, 1)
}

async function saveDictItem() {
  if (!dictForm.code || !dictForm.name) {
    ElMessage.warning('请填写字典编码与名称')
    return
  }
  await saveDict({ ...dictForm, items: dictForm.items })
  ElMessage.success('字典已保存')
  dictDialog.value = false
  fetchAll()
}

async function removeDictItemRow(row) {
  await ElMessageBox.confirm('删除字典「' + row.name + '」？', '提示', { type: 'warning' })
  await deleteDict(row.id)
  ElMessage.success('已删除')
  fetchAll()
}

const roleMap = {
  admin: { text: '超级管理员', type: 'danger' },
  academic: { text: '教务管理员', type: 'warning' },
  teacher: { text: '教师', type: 'primary' },
  auditor: { text: '审核员', type: 'success' },
  parent: { text: '家长', type: 'info' }
}
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>系统管理</h2>
        <p>用户、角色权限、数据字典与操作日志统一维护，所有敏感操作留痕可审计</p>
      </div>
    </div>

    <div class="card card-pad">
      <el-tabs v-model="tab">
        <!-- 用户 -->
        <el-tab-pane label="用户管理" name="users">
          <div class="toolbar">
            <el-input v-model="keyword" placeholder="搜索账号 / 姓名" clearable style="width: 220px" :prefix-icon="'Search'" @keyup.enter="fetchUsers" />
            <div class="spacer"></div>
            <el-button type="primary" @click="openUser(null)"><el-icon><Plus /></el-icon>新增用户</el-button>
          </div>
          <el-table v-loading="loading" :data="users" stripe>
            <el-table-column label="账号" width="130">
              <template #default="{ row }">
                <div class="flex">
                  <span class="avatar">{{ row.name.slice(0, 1) }}</span>
                  <span class="mono">{{ row.username }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="name" label="姓名" width="110" />
            <el-table-column label="角色" width="130">
              <template #default="{ row }">
                <el-tag :type="(roleMap[row.roleCode] || {}).type" size="small" round>{{ (roleMap[row.roleCode] || {}).text || row.roleCode }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="所属学校" min-width="130">
              <template #default="{ row }">{{ row.schoolId === 2 ? '实验初级中学' : row.schoolId === 1 ? '阳光第一小学' : '全部学校' }}</template>
            </el-table-column>
            <el-table-column prop="phone" label="手机号" width="130" />
            <el-table-column prop="lastLogin" label="最近登录" width="150" />
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-switch v-model="row.status" :active-value="1" :inactive-value="0" @change="toggleUser(row)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" align="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openUser(row)">编辑</el-button>
                <el-button link type="danger" @click="removeUser(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <span class="muted">共 {{ userTotal }} 个账号</span>
            <el-pagination v-model:current-page="userPage" layout="prev, pager, next" :total="userTotal" :page-size="10" background @current-change="fetchUsers" />
          </div>
        </el-tab-pane>

        <!-- 角色 -->
        <el-tab-pane label="角色权限" name="roles">
          <el-alert type="info" :closable="false" show-icon style="margin-bottom: 14px">
            基于 RBAC 模型：用户 → 角色 → 权限。教师角色在 Service 层叠加数据权限，仅可见本人任教班级数据。
          </el-alert>
          <el-table :data="roles" stripe>
            <el-table-column prop="name" label="角色名称" width="150" />
            <el-table-column prop="code" label="角色编码" width="130">
              <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
            </el-table-column>
            <el-table-column prop="description" label="说明" min-width="260" />
            <el-table-column prop="userCount" label="用户数" width="80" align="right" />
            <el-table-column label="权限项" width="90" align="right">
              <template #default="{ row }">{{ (row.permIds || []).length }} 项</template>
            </el-table-column>
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }">
                <el-tag :type="row.status ? 'success' : 'info'" size="small" round>{{ row.status ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" align="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openRole(row)">配置权限</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 字典 -->
        <el-tab-pane label="数据字典" name="dicts">
          <div class="toolbar">
            <span class="muted">字典统一维护课程类别、作品类型、审核状态等枚举值，供前后端共用</span>
            <div class="spacer"></div>
            <el-button type="primary" @click="openDict(null)"><el-icon><Plus /></el-icon>新增字典</el-button>
          </div>
          <el-table :data="dicts" stripe>
            <el-table-column type="expand">
              <template #default="{ row }">
                <div class="dict-items">
                  <el-tag v-for="(it, i) in row.items" :key="i" effect="plain" round class="dict-tag">
                    {{ it.label }} <span class="muted">{{ it.value }}</span>
                  </el-tag>
                  <span v-if="!row.items || !row.items.length" class="muted">暂无字典项</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="name" label="字典名称" min-width="140" />
            <el-table-column prop="code" label="字典编码" min-width="160">
              <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
            </el-table-column>
            <el-table-column label="字典项数量" width="110" align="right">
              <template #default="{ row }">{{ (row.items || []).length }}</template>
            </el-table-column>
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }">
                <el-tag :type="row.status ? 'success' : 'info'" size="small" round>{{ row.status ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" align="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openDict(row)">编辑</el-button>
                <el-button link type="danger" @click="removeDictItemRow(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 日志 -->
        <el-tab-pane label="系统日志" name="logs">
          <div class="log-tabs">
            <button class="log-tab" :class="{ active: logTab === 'op' }" @click="logTab = 'op'">操作日志</button>
            <button class="log-tab" :class="{ active: logTab === 'login' }" @click="logTab = 'login'">登录日志</button>
            <button class="log-tab" :class="{ active: logTab === 'bind' }" @click="logTab = 'bind'">家长绑定日志</button>
          </div>

          <el-table v-if="logTab === 'op'" :data="opLogs" size="small">
            <el-table-column prop="createdAt" label="时间" width="150" />
            <el-table-column prop="username" label="操作人" width="100" />
            <el-table-column prop="module" label="模块" width="110" />
            <el-table-column prop="action" label="操作内容" min-width="240" show-overflow-tooltip />
            <el-table-column prop="uri" label="请求地址" min-width="210">
              <template #default="{ row }"><span class="mono">{{ row.uri }}</span></template>
            </el-table-column>
            <el-table-column prop="ip" label="IP" width="120" />
            <el-table-column prop="cost" label="耗时(ms)" width="90" align="right" />
          </el-table>

          <el-table v-else-if="logTab === 'login'" :data="loginLogs" size="small">
            <el-table-column prop="createdAt" label="时间" width="150" />
            <el-table-column prop="username" label="账号" width="110" />
            <el-table-column prop="device" label="终端" min-width="170" />
            <el-table-column prop="ip" label="IP" width="120" />
            <el-table-column prop="location" label="登录地" width="120" />
            <el-table-column label="结果" width="110">
              <template #default="{ row }">
                <el-tag :type="row.status ? 'success' : 'danger'" size="small" round>{{ row.message }}</el-tag>
              </template>
            </el-table-column>
          </el-table>

          <el-table v-else :data="bindLogs" size="small">
            <el-table-column prop="createdAt" label="时间" width="150" />
            <el-table-column prop="studentName" label="学生" width="100" />
            <el-table-column prop="studentNo" label="学号" width="110" />
            <el-table-column prop="guardian" label="家长" width="100" />
            <el-table-column prop="phone" label="手机号" width="130" />
            <el-table-column prop="openid" label="微信 OpenID" min-width="190">
              <template #default="{ row }"><span class="mono">{{ row.openid }}</span></template>
            </el-table-column>
            <el-table-column label="结果" width="90">
              <template #default="{ row }"><el-tag type="success" size="small" round>{{ row.status }}</el-tag></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="userDialog" :title="userForm.id ? '编辑用户' : '新增用户'" width="520px">
      <el-form :model="userForm" label-position="top">
        <el-row :gutter="14">
          <el-col :span="12"><el-form-item label="登录账号"><el-input v-model="userForm.username" :disabled="!!userForm.id" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="姓名"><el-input v-model="userForm.name" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="角色">
              <el-select v-model="userForm.roleCode" style="width: 100%">
                <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属学校">
              <el-select v-model="userForm.schoolId" style="width: 100%" clearable>
                <el-option label="全部学校" :value="null" />
                <el-option label="阳光第一小学" :value="1" />
                <el-option label="实验初级中学" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="手机号"><el-input v-model="userForm.phone" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="userForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="userDialog = false">取消</el-button>
        <el-button type="primary" @click="saveUserItem">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="roleDialog" title="配置角色权限" width="560px">
      <div class="role-head">
        <el-input v-model="roleForm.name" placeholder="角色名称" style="width: 160px" />
        <el-input v-model="roleForm.code" placeholder="角色编码" style="width: 140px" :disabled="!!roleForm.id" />
        <el-input v-model="roleForm.description" placeholder="角色说明" />
      </div>
      <el-tree
        ref="treeRef"
        :data="permTree"
        :props="{ label: 'name', children: 'children' }"
        node-key="id"
        show-checkbox
        default-expand-all
        class="perm-tree"
      />
      <template #footer>
        <el-button @click="roleDialog = false">取消</el-button>
        <el-button type="primary" @click="saveRoleItem">保存权限</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dictDialog" :title="dictForm.id ? '编辑字典' : '新增字典'" width="600px">
      <el-form :model="dictForm" label-position="top">
        <el-row :gutter="14">
          <el-col :span="12"><el-form-item label="字典名称"><el-input v-model="dictForm.name" placeholder="如 课程类别" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="字典编码"><el-input v-model="dictForm.code" placeholder="如 course_category" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <div class="dict-editor">
        <div class="de-head">
          <span>字典项</span>
          <el-button size="small" text type="primary" @click="addDictItem">+ 添加</el-button>
        </div>
        <div v-for="(it, i) in dictForm.items" :key="i" class="de-row">
          <el-input v-model="it.label" placeholder="显示名称" style="width: 150px" />
          <el-input v-model="it.value" placeholder="值" style="width: 120px" />
          <el-input-number v-model="it.sort" :min="1" size="small" controls-position="right" style="width: 90px" />
          <el-button link type="danger" @click="removeDictItem(i)">删除</el-button>
        </div>
        <el-empty v-if="!dictForm.items || !dictForm.items.length" description="暂无字典项" :image-size="50" />
      </div>
      <template #footer>
        <el-button @click="dictDialog = false">取消</el-button>
        <el-button type="primary" @click="saveDictItem">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.avatar {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: #eaf0ff;
  color: var(--brand);
  display: grid;
  place-items: center;
  font-size: 11.5px;
  font-weight: 600;
  flex-shrink: 0;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}

.log-tabs {
  display: flex;
  gap: 6px;
  background: #f4f7fd;
  padding: 4px;
  border-radius: 9px;
  width: fit-content;
  margin-bottom: 14px;
}

.log-tab {
  border: none;
  background: transparent;
  padding: 6px 14px;
  border-radius: 7px;
  font-size: 12.5px;
  color: #5b6b88;
  cursor: pointer;
  font-family: inherit;
}

.log-tab.active {
  background: #fff;
  color: var(--brand);
  font-weight: 600;
  box-shadow: 0 2px 7px rgba(23, 35, 61, 0.07);
}

.dict-items {
  padding: 10px 40px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.dict-tag {
  background: #f7f9fe;
}

.role-head {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}

.perm-tree {
  max-height: 380px;
  overflow-y: auto;
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px;
}

.dict-editor {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 12px;
  margin-top: 6px;
}

.de-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 10px;
}

.de-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
</style>
