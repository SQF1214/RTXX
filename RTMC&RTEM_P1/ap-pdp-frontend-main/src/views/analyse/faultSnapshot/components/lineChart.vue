<template>
  <div ref="chartRef" class="line-chart"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  name: 'LineChart',
  props: {
    chartData: {
      type: Array,
      default: () => [],
    },
    thresholds: {
      type: Object,
      default: () => ({}),
    },
  },
  data() {
    return {
      chart: null,
    }
  },
  mounted() {
    this.initChart()
    window.addEventListener('resize', this.handleResize)
  },
  beforeDestroy() {
    if (this.chart) {
      this.chart.dispose()
      this.chart = null
    }
    window.removeEventListener('resize', this.handleResize)
  },
  watch: {
    chartData: {
      deep: true,
      handler() {
        this.$nextTick(() => {
          this.updateChart()
        })
      },
    },
  },
  methods: {
    initChart() {
      if (!this.$refs.chartRef) return
      this.chart = echarts.init(this.$refs.chartRef)
      this.updateChart()
    },
    updateChart() {
      if (!this.chart) return

      const option = {
        tooltip: { trigger: 'axis' },
        grid: { left: '60px', right: '20px', top: '20px', bottom: '20px' },
        xAxis: {
          type: 'category',
          data: this.chartData.map((d) => d.name),
        },
        yAxis: { type: 'value' },
        series: [
          {
            data: this.chartData.map((d) => d.value),
            type: 'line',
            smooth: true,
            lineStyle: { width: 2 },
            itemStyle: { color: '#409EFF' },
          },
        ],
      }

      // 阈值线
      if (this.thresholds.yellow) {
        option.series.push({
          type: 'line',
          markLine: {
            symbol: 'none',
            lineStyle: { color: 'orange' },
            data: [{ yAxis: this.thresholds.yellow }],
          },
        })
      }
      if (this.thresholds.red) {
        option.series.push({
          type: 'line',
          markLine: {
            symbol: 'none',
            lineStyle: { color: 'red' },
            data: [{ yAxis: this.thresholds.red }],
          },
        })
      }

      this.chart.setOption(option)
      this.handleResize()
    },
    handleResize() {
      if (this.chart) this.chart.resize()
    },
  },
}
</script>

<style scoped>
.line-chart {
  width: 100%;
  height: 100%;
}
</style>
