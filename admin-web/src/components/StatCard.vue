<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], default: 0 },
  unit: { type: String, default: '' },
  hint: { type: String, default: '' },
  tone: { type: String, default: 'blue' },
  icon: { type: String, default: 'DataLine' }
})
</script>

<template>
  <div class="stat" :class="tone">
    <div class="top">
      <span class="label">{{ label }}</span>
      <span class="ico"><el-icon :size="16"><component :is="icon" /></el-icon></span>
    </div>
    <div class="value">
      {{ value }}<small v-if="unit">{{ unit }}</small>
    </div>
    <div class="hint">{{ hint }}</div>
  </div>
</template>

<style scoped>
.stat {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  padding: 16px 18px 14px;
  position: relative;
  overflow: hidden;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.stat:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(23, 35, 61, 0.07);
}

.stat::after {
  content: '';
  position: absolute;
  right: -30px;
  top: -40px;
  width: 110px;
  height: 110px;
  border-radius: 50%;
  opacity: 0.08;
  background: currentColor;
}

.top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: var(--text-sub);
  font-size: 12.5px;
}

.ico {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  background: currentColor;
  color: #fff;
  opacity: 0.85;
}

.value {
  font-size: 27px;
  font-weight: 700;
  letter-spacing: 0.5px;
  margin: 10px 0 4px;
  color: var(--text-main);
}

.value small {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-sub);
  margin-left: 4px;
}

.hint {
  font-size: 11.5px;
  color: #94a3b8;
}

.blue {
  color: #2f62f0;
}

.green {
  color: #12a56d;
}

.orange {
  color: #f59e0b;
}

.purple {
  color: #7c5cff;
}

.red {
  color: #e5484d;
}
</style>
