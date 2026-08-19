<template>
  <div ref="chartRef" style="width: 100%; height: 100%;"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  name: 'VerticalDualBarChart',
  props: {
    chartData: {
      type: Object,
      required: true,
    },
    autoResize: {
      type: Boolean,
      default: true,
    },
  },
  data() {
    return { chartInstance: null }
  },
  mounted() {
    this.initChart()
    if (this.autoResize) window.addEventListener('resize', this.resizeChart)
  },
  beforeDestroy() {
    if (this.autoResize) window.removeEventListener('resize', this.resizeChart)
    if (this.chartInstance) this.chartInstance.dispose()
  },
  watch: {
    chartData: {
      handler: 'updateChart',
      deep: true,
    },
  },
  methods: {
    initChart() {
      this.chartInstance = echarts.init(this.$refs.chartRef)
      this.updateChart()
    },
    resizeChart() {
      if (this.chartInstance) this.chartInstance.resize()
    },
    updateChart() {
      if (!this.chartInstance || !this.chartData) return

      const option = {
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
        },
        legend: {
          top: 0,
          right: 10,
          itemWidth: 14,
          itemHeight: 14,
          icon: 'roundRect',
        },
        grid: {
          left: '2%',
          right: '2%',
          top: '10%',
          bottom: '3%',
          containLabel: true,
        },
        xAxis: {
          type: 'category',
          data: this.chartData.dates,
          axisLabel: {
            color: '#333',
            fontSize: 12,
          },
          axisLine: { lineStyle: { color: '#ccc' } },
        },
        yAxis: {
          type: 'value',
          axisLine: { lineStyle: { color: '#333' } },
          axisTick: { show: false },
          axisLable: {
            color: '#333',
            fontSize: 12,
          },
          splitLine: { lineStyle: { type: 'dashed', color: '#eee' } },
        },
        series: [
          {
            name: 'RTMC',
            type: 'bar',
            data: this.chartData.RTMC,
            itemStyle: { color: '#004EA8' },
            barWidth: 15,
          },
          {
            name: 'RTEM',
            type: 'bar',
            data: this.chartData.RTEM,
            itemStyle: { color: '#FEDB00' },
            barWidth: 15,
          },
        ],
      }

      this.chartInstance.setOption(option, true)
    },
  },
}
</script>
