<script setup>
import { computed } from 'vue'

const props = defineProps({
  labels: { type: Array, default: () => [] },
  series: { type: Array, default: () => [] },
  height: { type: Number, default: 220 }
})

const W = 620
const H = 220
const PAD = { l: 34, r: 14, t: 16, b: 26 }

const max = computed(() => {
  const values = props.series.flatMap((s) => s.data || [])
  return Math.max(...values, 1)
})

const innerW = W - PAD.l - PAD.r
const innerH = H - PAD.t - PAD.b

function x(i) {
  const n = props.labels.length || 1
  return PAD.l + (n === 1 ? innerW / 2 : (i / (n - 1)) * innerW)
}

function y(v) {
  return PAD.t + innerH - (v / max.value) * innerH
}

function path(data) {
  if (!data.length) return ''
  return data.map((v, i) => (i === 0 ? 'M' : 'L') + x(i).toFixed(1) + ' ' + y(v).toFixed(1)).join(' ')
}

function area(data) {
  if (!data.length) return ''
  return path(data) + ` L ${x(data.length - 1)} ${PAD.t + innerH} L ${PAD.l} ${PAD.t + innerH} Z`
}

const gridLines = computed(() => [0, 0.25, 0.5, 0.75, 1].map((r) => PAD.t + innerH * r))
</script>

<template>
  <div class="line-chart">
    <svg :viewBox="`0 0 ${W} ${H}`" preserveAspectRatio="none" :style="{ height: height + 'px' }">
      <defs>
        <linearGradient id="lineFill" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#2f62f0" stop-opacity="0.22" />
          <stop offset="100%" stop-color="#2f62f0" stop-opacity="0.01" />
        </linearGradient>
      </defs>
      <g>
        <line v-for="(g, i) in gridLines" :key="i" :x1="PAD.l" :x2="W - PAD.r" :y1="g" :y2="g" stroke="#eef2f9" />
      </g>
      <template v-for="(s, si) in series" :key="si">
        <path v-if="si === 0" :d="area(s.data)" fill="url(#lineFill)" />
        <path :d="path(s.data)" fill="none" :stroke="s.color || '#2f62f0'" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" />
        <circle
          v-for="(v, i) in s.data"
          :key="i"
          :cx="x(i)"
          :cy="y(v)"
          r="3.4"
          fill="#fff"
          :stroke="s.color || '#2f62f0'"
          stroke-width="2"
        />
      </template>
      <g>
        <text
          v-for="(l, i) in labels"
          :key="i"
          :x="x(i)"
          :y="H - 6"
          text-anchor="middle"
          font-size="10.5"
          fill="#94a3b8"
        >{{ l }}</text>
      </g>
    </svg>
    <div class="legend">
      <span v-for="(s, i) in series" :key="i">
        <i :style="{ background: s.color || '#2f62f0' }"></i>{{ s.name }}
      </span>
    </div>
  </div>
</template>

<style scoped>
.line-chart svg {
  width: 100%;
  display: block;
}

.legend {
  display: flex;
  gap: 18px;
  justify-content: flex-end;
  font-size: 12px;
  color: var(--text-sub);
  margin-top: -6px;
}

.legend i {
  display: inline-block;
  width: 16px;
  height: 3px;
  border-radius: 2px;
  margin-right: 6px;
  vertical-align: middle;
}
</style>
