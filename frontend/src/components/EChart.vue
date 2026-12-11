<template>
  <div class="echart-wrap" :style="{ height: heightStyle }">
    <div ref="chartRef" class="echart-canvas" />
    <div v-if="showEmpty" class="echart-empty">{{ emptyText }}</div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

/**
 * 通用 ECharts 容器。
 *
 * 只负责实例生命周期、响应式尺寸与空数据占位，业务图表配置由调用方传入 option。
 * 商家首页用法：
 *   <EChart :option="salesOption" :loading="loading" height="300px" />
 *
 * 注意：option 必须是 ECharts 原生配置；组件用 notMerge 方式整体替换，
 * 避免不同数据集之间残留上一次的 series。
 */
const props = defineProps({
  /** ECharts 配置项，null 或 series 全为空时显示占位 */
  option: { type: Object, default: null },
  /** 高度：数字按 px 处理，也可直接传 '300px' / '40vh' */
  height: { type: [Number, String], default: 300 },
  loading: { type: Boolean, default: false },
  emptyText: { type: String, default: '暂无数据' }
})

const emit = defineEmits(['chart-click'])

const chartRef = ref(null)
const chart = ref(null)
let resizeObserver = null

const heightStyle = computed(() =>
  typeof props.height === 'number' ? `${props.height}px` : props.height
)

const isEmpty = computed(() => {
  const option = props.option
  if (!option) return true
  const series = Array.isArray(option.series)
    ? option.series
    : option.series
      ? [option.series]
      : []
  if (series.length === 0) return false
  return series.every((item) => {
    const data = item?.data
    return Array.isArray(data) ? data.length === 0 : !data
  })
})

const showEmpty = computed(() => !props.loading && isEmpty.value)

function render() {
  if (!chart.value) return
  if (isEmpty.value) {
    chart.value.clear()
    return
  }
  chart.value.setOption(props.option, true)
}

function syncLoading() {
  if (!chart.value) return
  if (props.loading) {
    chart.value.showLoading('default', {
      text: '加载中...',
      color: '#409eff',
      maskColor: 'rgba(255, 255, 255, 0.6)'
    })
  } else {
    chart.value.hideLoading()
  }
}

onMounted(() => {
  chart.value = echarts.init(chartRef.value)
  chart.value.on('click', (params) => emit('chart-click', params))

  resizeObserver = new ResizeObserver(() => chart.value?.resize())
  resizeObserver.observe(chartRef.value)

  render()
  syncLoading()
})

watch(
  () => props.option,
  () => nextTick(render),
  { deep: true }
)

watch(
  () => props.loading,
  () =>
    nextTick(() => {
      syncLoading()
      // loading 结束且此前是空数据时，补一次渲染
      if (!props.loading) render()
    })
)

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  resizeObserver = null
  chart.value?.dispose()
  chart.value = null
})

// 需要手动触发 resize 或访问原生实例时使用
// const chartRef = ref(null); chartRef.value?.getInstance()
defineExpose({
  getInstance: () => chart.value,
  resize: () => chart.value?.resize()
})
</script>

<style scoped>
.echart-wrap {
  position: relative;
  width: 100%;
  min-height: 120px;
}
.echart-canvas {
  width: 100%;
  height: 100%;
}
.echart-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  font-size: 13px;
  background: #fafafa;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
}
</style>
