<script setup>
import { computed } from 'vue'

const props = defineProps({
  data: { type: Array, default: () => [] },
  size: { type: Number, default: 168 },
  thickness: { type: Number, default: 18 },
  centerLabel: { type: String, default: '' }
})

const palette = ['#2f62f0', '#12a56d', '#f59e0b', '#7c5cff', '#14b8a6', '#ef6c8a', '#64748b']

const total = computed(() => props.data.reduce((s, d) => s + Number(d.value || 0), 0) || 1)

const gradient = computed(() => {
  let acc = 0
  const parts = props.data.map((d, i) => {
    const start = (acc / total.value) * 100
    acc += Number(d.value || 0)
    const end = (acc / total.value) * 100
    const color = d.color || palette[i % palette.length]
    return `${color} ${start}% ${end}%`
  })
  return `conic-gradient(${parts.join(', ')})`
})

const legend = computed(() =>
  props.data.map((d, i) => ({
    ...d,
    color: d.color || palette[i % palette.length],
    percent: Math.round((Number(d.value || 0) / total.value) * 100)
  }))
)
</script>

<template>
  <div class="donut-wrap">
    <div class="donut" :style="{ width: size + 'px', height: size + 'px', background: gradient }">
      <div class="hole">
        <strong>{{ total }}</strong>
        <span>{{ centerLabel || '总计' }}</span>
      </div>
    </div>
    <div class="legend">
      <div v-for="(l, i) in legend" :key="i" class="item">
        <span class="dot" :style="{ background: l.color }"></span>
        <span class="name">{{ l.name }}</span>
        <span class="num">{{ l.value }}</span>
        <span class="pct">{{ l.percent }}%</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.donut-wrap {
  display: flex;
  align-items: center;
  gap: 26px;
  flex-wrap: wrap;
}

.donut {
  border-radius: 50%;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  position: relative;
}

.hole {
  width: 66%;
  height: 66%;
  background: #fff;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.hole strong {
  font-size: 24px;
  font-weight: 700;
}

.hole span {
  font-size: 11px;
  color: var(--text-sub);
}

.legend {
  flex: 1;
  min-width: 170px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
}

.dot {
  width: 9px;
  height: 9px;
  border-radius: 3px;
  flex-shrink: 0;
}

.name {
  flex: 1;
  color: #475569;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.num {
  font-weight: 600;
}

.pct {
  width: 38px;
  text-align: right;
  color: #94a3b8;
}
</style>
