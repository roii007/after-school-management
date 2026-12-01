<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listPrizes, savePrize, listOrders, handleOrder, deliverOrder, listPickup, savePickup } from '@/api'
import { img } from '@/api/mockdb'

const tab = ref('prizes')
const prizes = ref([])
const orders = ref([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const statusFilter = ref('')
const pickup = ref([])
const loading = ref(false)

const prizeDialog = ref(false)
const pickupDialog = ref(false)
const prizeForm = reactive({})
const pickupForm = reactive({})

async function fetchPrizes() {
  const res = await listPrizes({ page: 1, pageSize: 100 })
  prizes.value = res.list
}

async function fetchOrders() {
  loading.value = true
  try {
    const res = await listOrders({ page: page.value, pageSize: 10, keyword: keyword.value, filters: { status: statusFilter.value } })
    orders.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

async function fetchPickup() {
  pickup.value = await listPickup()
}

onMounted(() => {
  fetchPrizes()
  fetchOrders()
  fetchPickup()
})

function openPrize(row) {
  Object.keys(prizeForm).forEach((k) => delete prizeForm[k])
  if (row) Object.assign(prizeForm, { ...row })
  else
    Object.assign(prizeForm, {
      name: '', points: 100, stock: 10, status: 1,
      image: img('school reward gift on desk, product photo, clean background', 'square')
    })
  prizeDialog.value = true
}

async function savePrizeItem() {
  if (!prizeForm.name) {
    ElMessage.warning('请填写奖品名称')
    return
  }
  await savePrize({ ...prizeForm })
  ElMessage.success('奖品已保存')
  prizeDialog.value = false
  fetchPrizes()
}

async function approve(row) {
  await ElMessageBox.confirm('通过后将从学生积分账户扣除 ' + row.points + ' 积分，确认通过？', '兑换审核', { type: 'warning' })
  try {
    await handleOrder({ id: row.id, pass: true })
    ElMessage.success('已通过，等待线下领取')
    fetchOrders()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function reject(row) {
  const { value } = await ElMessageBox.prompt('请填写驳回原因', '驳回兑换申请', { inputPlaceholder: '如：积分不足 / 奖品暂无库存' })
  await handleOrder({ id: row.id, pass: false, remark: value })
  ElMessage.success('已驳回')
  fetchOrders()
}

async function deliver(row) {
  await deliverOrder(row.id)
  ElMessage.success('已核销领取')
  fetchOrders()
}

function openPickup(row) {
  Object.keys(pickupForm).forEach((k) => delete pickupForm[k])
  if (row) Object.assign(pickupForm, { ...row })
  else Object.assign(pickupForm, { name: '', address: '', contact: '', phone: '', status: 1 })
  pickupDialog.value = true
}

async function savePickupItem() {
  await savePickup({ ...pickupForm })
  ElMessage.success('领取点已保存')
  pickupDialog.value = false
  fetchPickup()
}

const orderStatus = {
  pending: { text: '待审核', type: 'warning' },
  approved: { text: '待领取', type: 'primary' },
  delivered: { text: '已领取', type: 'success' },
  rejected: { text: '已驳回', type: 'danger' }
}
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>奖品与兑换</h2>
        <p>积分兑换订单经审核通过后扣减积分，学生到指定领取点线下核销，形成激励闭环</p>
      </div>
    </div>

    <div class="card card-pad">
      <el-tabs v-model="tab">
        <el-tab-pane label="奖品管理" name="prizes">
          <div class="toolbar">
            <span class="muted">共 {{ prizes.length }} 个奖品，库存为 0 时自动下架</span>
            <div class="spacer"></div>
            <el-button type="primary" @click="openPrize(null)"><el-icon><Plus /></el-icon>新增奖品</el-button>
          </div>
          <div class="prize-grid">
            <div v-for="p in prizes" :key="p.id" class="prize-card" :class="{ off: p.status === 0 }">
              <div class="pimg">
                <img :src="p.image" :alt="p.name" loading="lazy" />
                <span class="stock" :class="{ zero: p.stock <= 0 }">库存 {{ p.stock }}</span>
              </div>
              <div class="pbody">
                <strong>{{ p.name }}</strong>
                <div class="prow">
                  <span class="points"><el-icon><Coin /></el-icon>{{ p.points }} 积分</span>
                  <span class="muted">已兑 {{ p.sold }}</span>
                </div>
                <div class="pfoot">
                  <el-tag size="small" :type="p.status ? 'success' : 'info'" round>{{ p.status ? '上架中' : '已下架' }}</el-tag>
                  <el-button link type="primary" @click="openPrize(p)">编辑</el-button>
                </div>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="兑换订单" name="orders">
          <div class="toolbar">
            <el-input v-model="keyword" placeholder="搜索订单号 / 学生 / 奖品" clearable style="width: 250px" :prefix-icon="'Search'" @keyup.enter="fetchOrders" />
            <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 130px" @change="fetchOrders">
              <el-option label="待审核" value="pending" />
              <el-option label="待领取" value="approved" />
              <el-option label="已领取" value="delivered" />
              <el-option label="已驳回" value="rejected" />
            </el-select>
            <div class="spacer"></div>
            <span class="muted">共 {{ total }} 个订单</span>
          </div>
          <el-table v-loading="loading" :data="orders" stripe>
            <el-table-column prop="orderNo" label="订单号" width="170">
              <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
            </el-table-column>
            <el-table-column prop="studentName" label="学生" width="100" />
            <el-table-column prop="prizeName" label="兑换奖品" min-width="160" />
            <el-table-column label="消耗积分" width="100" align="right">
              <template #default="{ row }"><span class="neg">-{{ row.points }}</span></template>
            </el-table-column>
            <el-table-column prop="pickupName" label="领取点" min-width="130" />
            <el-table-column prop="createdAt" label="申请时间" width="150" />
            <el-table-column label="状态" width="96" align="center">
              <template #default="{ row }">
                <el-tag :type="orderStatus[row.status].type" size="small" round effect="light">{{ orderStatus[row.status].text }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160" align="right">
              <template #default="{ row }">
                <template v-if="row.status === 'pending'">
                  <el-button link type="primary" @click="approve(row)">通过</el-button>
                  <el-button link type="danger" @click="reject(row)">驳回</el-button>
                </template>
                <el-button v-else-if="row.status === 'approved'" link type="success" @click="deliver(row)">标记领取</el-button>
                <span v-else class="muted">{{ row.remark || '—' }}</span>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <span class="muted">第 {{ page }} 页</span>
            <el-pagination v-model:current-page="page" layout="prev, pager, next" :total="total" :page-size="10" background @current-change="fetchOrders" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="领取点" name="pickup">
          <div class="toolbar">
            <span class="muted">维护线下领取点信息，兑换订单审核通过后展示给学生家长</span>
            <div class="spacer"></div>
            <el-button type="primary" @click="openPickup(null)"><el-icon><Plus /></el-icon>新增领取点</el-button>
          </div>
          <el-table :data="pickup" stripe>
            <el-table-column prop="name" label="领取点名称" min-width="150" />
            <el-table-column prop="address" label="详细地址" min-width="240" />
            <el-table-column prop="contact" label="联系人" width="100" />
            <el-table-column prop="phone" label="联系电话" width="140" />
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.status ? 'success' : 'info'" size="small" round>{{ row.status ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="right">
              <template #default="{ row }"><el-button link type="primary" @click="openPickup(row)">编辑</el-button></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="prizeDialog" :title="prizeForm.id ? '编辑奖品' : '新增奖品'" width="560px">
      <el-form :model="prizeForm" label-position="top">
        <el-row :gutter="14">
          <el-col :span="14"><el-form-item label="奖品名称"><el-input v-model="prizeForm.name" /></el-form-item></el-col>
          <el-col :span="10"><el-form-item label="所需积分"><el-input-number v-model="prizeForm.points" :min="1" :step="10" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="库存数量"><el-input-number v-model="prizeForm.stock" :min="0" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="上架状态">
              <el-switch v-model="prizeForm.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="奖品图片地址"><el-input v-model="prizeForm.image" /></el-form-item>
        <img v-if="prizeForm.image" :src="prizeForm.image" class="preview" alt="" />
      </el-form>
      <template #footer>
        <el-button @click="prizeDialog = false">取消</el-button>
        <el-button type="primary" @click="savePrizeItem">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pickupDialog" :title="pickupForm.id ? '编辑领取点' : '新增领取点'" width="520px">
      <el-form :model="pickupForm" label-position="top">
        <el-form-item label="领取点名称"><el-input v-model="pickupForm.name" /></el-form-item>
        <el-form-item label="详细地址"><el-input v-model="pickupForm.address" /></el-form-item>
        <el-row :gutter="14">
          <el-col :span="12"><el-form-item label="联系人"><el-input v-model="pickupForm.contact" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="pickupForm.phone" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="状态">
          <el-switch v-model="pickupForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pickupDialog = false">取消</el-button>
        <el-button type="primary" @click="savePickupItem">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.prize-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
  gap: 14px;
}

.prize-card {
  border: 1px solid var(--line);
  border-radius: 12px;
  overflow: hidden;
  transition: all 0.16s ease;
}

.prize-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 22px rgba(23, 35, 61, 0.07);
}

.prize-card.off {
  opacity: 0.62;
}

.pimg {
  position: relative;
  height: 130px;
  background: #f2f6fd;
}

.pimg img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.stock {
  position: absolute;
  top: 8px;
  right: 8px;
  background: rgba(12, 26, 51, 0.72);
  color: #fff;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
}

.stock.zero {
  background: rgba(229, 72, 77, 0.9);
}

.pbody {
  padding: 11px 12px;
}

.pbody strong {
  font-size: 13.5px;
}

.prow {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 6px 0 8px;
}

.points {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #f59e0b;
  font-weight: 600;
  font-size: 13px;
}

.pfoot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-top: 1px dashed #eef2f9;
  padding-top: 7px;
}

.neg {
  color: #e5484d;
  font-weight: 600;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}

.preview {
  width: 120px;
  height: 120px;
  object-fit: cover;
  border-radius: 10px;
  border: 1px solid var(--line);
}
</style>
