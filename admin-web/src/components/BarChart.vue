<script setup>
import { computed } from 'vue'

const props = defineProps({
  data: { type: Array, default: () => [] },
  height: { type: Number, default: 220 },
  color: { type: String, default: '#2f62f0' },
  unit: { type: String, default: '' }
})

const max = computed(() => Math.max(...props.data.map((d) => Number(d.value) || 0), 1))
</script>

<template>
  <div class="bar" :style="{ height: height + 'px' }">
    <div class="grid">
      <span v-for="i in 4" :key="i" class="gline"></span>
    </div>
    <div class="bars">
      <div v-for="(d, i) in data" :key="i" class="col">
        <div class="bar-wrap">
          <div
            class="fill"
            :style="{
              height: Math.max((Number(d.value) / max) * 100, 2) + '%',
              background: d.color || 'linear-gradient(180deg, #6f9bff, ' + color + ')'
            }"
          >
            <span class="val">{{ d.value }}{{ unit }}</span>
          </div>
        </div>
        <div class="xlabel" :title="d.label">{{ d.label }}</div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.bar {
  position: relative;
  padding: 18px 6px 0;
}

.grid {
  position: absolute;
  inset: 18px 6px 30px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.gline {
  height: 1px;
  background: #eef2f9;
}

.bars {
  position: relative;
  display: flex;
  align-items: flex-end;
  gap: 8px;
  height: 100%;
  padding-bottom: 26px;
}

.col {
  flex: 1;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  min-width: 0;
}

.bar-wrap {
  height: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.fill {
  width: 72%;
  max-width: 46px;
  border-radius: 7px 7px 3px 3px;
  position: relative;
  transition: height 0.5s cubic-bezier(0.22, 1, 0.36, 1);
  min-height: 4px;
}

.val {
  position: absolute;
  top: -18px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 11px;
  color: #475569;
  white-space: nowrap;
}

.xlabel {
  font-size: 11px;
  color: var(--text-sub);
  text-align: center;
  margin-top: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
