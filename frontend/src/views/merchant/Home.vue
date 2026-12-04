<template>
  <div class="page-container">
    <el-row :gutter="16">
      <el-col :span="8">
        <el-card>
          <div class="stat">
            <div class="label">今日销售额</div>
            <div class="value">￥0.00</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <div class="stat">
            <div class="label">今日订单量</div>
            <div class="value">0</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <div class="stat">
            <div class="label">热销菜品</div>
            <div class="value">--</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="chart-card">
      <template #header>近 7 日销售趋势（示例数据）</template>
      <div ref="chartRef" class="chart"></div>
    </el-card>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'

const chartRef = ref(null)
let chart = null

onMounted(() => {
  chart = echarts.init(chartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
    },
    yAxis: { type: 'value' },
    series: [
      {
        name: '销售额',
        type: 'bar',
        data: [120, 200, 150, 80, 70, 110, 130],
        itemStyle: { color: '#409eff' }
      }
    ]
  })
})

onBeforeUnmount(() => {
  chart?.dispose()
})
</script>

<style scoped>
.stat {
  text-align: center;
}
.label {
  color: #909399;
  font-size: 13px;
}
.value {
  font-size: 24px;
  font-weight: 600;
  margin-top: 8px;
}
.chart-card {
  margin-top: 16px;
}
.chart {
  height: 320px;
}
</style>
