<template>
  <div ref="chartRef" style="width: 100%; height: 100%;"></div>
</template>

<script>
// ECharts 5 写法
import * as echarts from 'echarts'

export default {
  name: 'GaugeChart',
  props: {
    max: { type: Number, default: 24000 }, // 刻度最大值
    expected: { type: Number, required: true }, // 预计能耗
    actual: { type: Number, required: true }, // 实际能耗
  },
  data() {
    return { chartInstance: null }
  },
  mounted() {
    this.initChart()
    window.addEventListener('resize', this.resizeChart)
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.resizeChart)
    if (this.chartInstance) this.chartInstance.dispose()
  },
  watch: {
    expected: 'updateChart',
    actual: 'updateChart',
  },
  methods: {
    initChart() {
      this.chartInstance = echarts.init(this.$refs.chartRef)
      this.updateChart()
    },
    resizeChart() {
      if (this.chartInstance) this.chartInstance.resize()
    },
    // 计算弧段颜色：蓝(已走) + 绿(未达) / 红(超出) + 灰(其余)
    buildAxisSegments(expected, actual, max) {
      const BLUE = '#004EA8'
      const GREEN = '#4caf50'
      const RED = '#f44336'
      const GREY = '#e0e0e0'

      const clamp01 = (v) => Math.max(0, Math.min(1, v))
      const eR = clamp01(expected / max)
      const aR = clamp01(actual / max)

      let segments
      if (actual >= expected) {
        // 0~eR 蓝，eR~aR 红，aR~1 灰
        segments = [[eR, BLUE], [aR, RED], [1, GREY]]
      } else {
        // 0~aR 蓝，aR~eR 绿，eR~1 灰
        segments = [[aR, BLUE], [eR, GREEN], [1, GREY]]
      }
      return segments
    },
    updateChart() {
      if (!this.chartInstance) return

      const expected = Number(this.expected) || 0
      const actual = Number(this.actual) || 0
      const max = Number(this.max)

      // 刻度最大值：取两者最大；都为 0 时设为 1，保证指针在最左且刻度正常

      const axisSegments = this.buildAxisSegments(expected, actual, max)

      const option = {
        tooltip: {
          position: function (point, params, dom, rect, size) {
            // 控制提示框位置，例如始终保持在图表内
            return [point[0] + 5, point[1] - 20]; // 根据实际情况调整偏移量
          },
          formatter: (p) => `${p.name}<br/>${p.value}`,
        },

        series: [
          {
            type: 'gauge',
            startAngle: 180, // 从左侧开始
            endAngle: 0, // 到右侧结束
            min: 0,
            max,
            splitNumber: 5,
            axisLine: {
              lineStyle: {
                width: 14,
                color: axisSegments,
              },
            },
            center: ['50%', '60%'],
            radius: '75%',
            axisTick: {
              length: 0,
              distance: 0,
            },
            splitLine: {
              length: 6, //刻度节点线长度
              lineStyle: {
                width: 1,
                color: 'rgba(0,0,0, 0.6)',
              }, //刻度节点线
              distance: 0,
            },
            axisLabel: {
              color: '#7B7D7E',
              fontSize: 6,
            },
            pointer: {
              // 两根指针共用样式
              length: '70%',
              width: 4,
            },
            anchor: {
              show: true,
              size: 10,
            },
            title: { show: false },
            detail: { show: false },
            data: [
              { value: expected, name: '预计' },
              { value: actual, name: '实际' },
            ],
          },
        ],
      }

      this.chartInstance.setOption(option, true)
    },
  },
}
</script>
