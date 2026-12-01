<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '@/api'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const accounts = [
  { label: '系统管理员', username: 'admin', desc: '全部模块与数据' },
  { label: '教务管理员', username: 'jiaowu', desc: '学籍 / 教务 / 统计' },
  { label: '教师', username: 'teacher01', desc: '任教班级数据隔离' },
  { label: '家长', username: 'parent01', desc: '移动端查看孩子成长' }
]

function useAccount(username) {
  form.username = username
  form.password = '123456'
}

async function submit() {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const session = await login(form)
      ElMessage.success('欢迎回来，' + session.name)
      if (session.roleCode === 'teacher' || session.roleCode === 'parent') {
        router.replace('/m')
      } else {
        router.replace('/dashboard')
      }
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      loading.value = false
    }
  })
}
</script>

<template>
  <div class="login">
    <div class="brand">
      <div class="brand-inner">
        <div class="brand-tag">课后服务 · 教学管理系统</div>
        <h1>让每一份作品<br />都被看见</h1>
        <p class="lead">
          面向中小学课后服务场景，打通「学校—教师—课程—班级—学生」教学组织关系，
          建成「作品上传 → 审核 → 点评 → 积分」的过程性评价闭环。
        </p>
        <div class="features">
          <div class="feature">
            <div class="fi"><el-icon><Share /></el-icon></div>
            <div><strong>教学组织建模</strong><span>学校 / 班级 / 课程 / 课时四级贯通</span></div>
          </div>
          <div class="feature">
            <div class="fi"><el-icon><CircleCheck /></el-icon></div>
            <div><strong>作品审核流转</strong><span>待审核 → 通过 / 驳回，全程留痕</span></div>
          </div>
          <div class="feature">
            <div class="fi"><el-icon><Medal /></el-icon></div>
            <div><strong>积分激励闭环</strong><span>点评分级计分，奖品兑换可核销</span></div>
          </div>
        </div>
        <div class="stats">
          <div><b>35</b><span>数据表</span></div>
          <div><b>6</b><span>业务域</span></div>
          <div><b>85</b><span>REST 接口</span></div>
          <div><b>3</b><span>端协同</span></div>
        </div>
      </div>
      <div class="glow g1"></div>
      <div class="glow g2"></div>
    </div>

    <div class="panel">
      <div class="form-wrap">
        <div class="mobile-logo">
          <div class="mark">课</div>
          <div>
            <strong>课后服务教学管理平台</strong>
            <span>After-school Service Management</span>
          </div>
        </div>
        <h2>登录管理端</h2>
        <p class="sub">请使用分配的账号登录，演示环境密码统一为 123456</p>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="账号 / 手机号" :prefix-icon="'User'" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="登录密码" :prefix-icon="'Lock'" />
          </el-form-item>
          <div class="row-between">
            <el-checkbox>记住我</el-checkbox>
            <span class="link">忘记密码？</span>
          </div>
          <el-button type="primary" class="submit" :loading="loading" @click="submit">登 录</el-button>
        </el-form>

        <div class="quick">
          <div class="quick-title">演示账号（点击填充）</div>
          <div class="quick-grid">
            <button v-for="a in accounts" :key="a.username" class="quick-item" @click="useAccount(a.username)">
              <strong>{{ a.label }}</strong>
              <span>{{ a.username }}</span>
              <em>{{ a.desc }}</em>
            </button>
          </div>
        </div>

        <div class="foot">
          <router-link to="/m">进入教师 / 家长移动端 →</router-link>
          <span>© 2024 课后服务教学管理平台</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  min-height: 100vh;
  background: #fff;
}

.brand {
  position: relative;
  overflow: hidden;
  background: radial-gradient(120% 120% at 10% 0%, #1c3d8f 0%, #0b1a34 55%, #081226 100%);
  color: #fff;
  padding: 64px 64px 48px;
  display: flex;
  align-items: center;
}

.brand-inner {
  position: relative;
  z-index: 2;
  max-width: 520px;
}

.brand-tag {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.14);
  font-size: 12.5px;
  letter-spacing: 1px;
  color: #b9cdf4;
}

h1 {
  font-size: 44px;
  line-height: 1.28;
  margin: 26px 0 18px;
  letter-spacing: 1px;
  font-weight: 700;
}

.lead {
  color: #a7bad9;
  line-height: 1.9;
  font-size: 14.5px;
  margin: 0 0 34px;
}

.features {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.feature {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.fi {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: rgba(79, 139, 255, 0.16);
  border: 1px solid rgba(79, 139, 255, 0.35);
  color: #86b0ff;
  display: grid;
  place-items: center;
  font-size: 17px;
  flex-shrink: 0;
}

.feature strong {
  display: block;
  font-size: 14.5px;
  margin-bottom: 3px;
}

.feature span {
  font-size: 12.5px;
  color: #8ea5c9;
}

.stats {
  display: flex;
  gap: 40px;
  margin-top: 46px;
  padding-top: 26px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.stats b {
  display: block;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 1px;
}

.stats span {
  font-size: 12px;
  color: #8ea5c9;
}

.glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  opacity: 0.55;
}

.g1 {
  width: 420px;
  height: 420px;
  background: #2f62f0;
  right: -140px;
  top: -120px;
}

.g2 {
  width: 320px;
  height: 320px;
  background: #14b8a6;
  left: -120px;
  bottom: -140px;
  opacity: 0.25;
}

.panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  background: linear-gradient(180deg, #ffffff 0%, #f7f9fe 100%);
}

.form-wrap {
  width: 100%;
  max-width: 400px;
}

.mobile-logo {
  display: none;
}

h2 {
  font-size: 26px;
  margin: 0 0 8px;
  letter-spacing: 0.5px;
}

.sub {
  color: var(--text-sub);
  font-size: 13px;
  margin: 0 0 28px;
}

.row-between {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: -4px 0 20px;
  font-size: 13px;
}

.link {
  color: var(--brand);
  cursor: pointer;
}

.submit {
  width: 100%;
  height: 46px;
  font-size: 15px;
  letter-spacing: 4px;
  border-radius: 10px;
  background: linear-gradient(135deg, #3f7bff, #2f62f0);
  border: none;
  box-shadow: 0 10px 22px rgba(47, 98, 240, 0.28);
}

.quick {
  margin-top: 30px;
  padding-top: 22px;
  border-top: 1px dashed var(--line);
}

.quick-title {
  font-size: 12.5px;
  color: var(--text-sub);
  margin-bottom: 12px;
}

.quick-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.quick-item {
  text-align: left;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px 12px;
  cursor: pointer;
  transition: all 0.18s ease;
  font-family: inherit;
}

.quick-item:hover {
  border-color: #b8ccff;
  background: #f6f9ff;
  transform: translateY(-1px);
}

.quick-item strong {
  display: block;
  font-size: 13px;
  color: var(--text-main);
}

.quick-item span {
  font-size: 11.5px;
  color: var(--brand);
  font-family: monospace;
}

.quick-item em {
  display: block;
  font-style: normal;
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
}

.foot {
  margin-top: 26px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 12px;
  color: #94a3b8;
}

@media (max-width: 960px) {
  .login {
    grid-template-columns: 1fr;
  }
  .brand {
    display: none;
  }
  .mobile-logo {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 26px;
  }
  .mobile-logo .mark {
    width: 42px;
    height: 42px;
    border-radius: 12px;
    background: linear-gradient(135deg, #4f8bff, #2f62f0);
    color: #fff;
    font-weight: 700;
    display: grid;
    place-items: center;
  }
  .mobile-logo strong {
    display: block;
    font-size: 15px;
  }
  .mobile-logo span {
    font-size: 11px;
    color: var(--text-sub);
  }
  .panel {
    padding: 28px 22px;
  }
}
</style>
