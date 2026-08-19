<template>
  <div ref="chartRef" :style="{ width: '100%', height: '100%' }"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  name: 'TrendChart',
  props: {
    chartData: {
      type: Object,
      required: true,
      default: () => ({ xData: [], seriesData: [] }),
    },
    autoResize: {
      type: Boolean,
      default: true,
    },
  },
  data() {
    return {
      chartInstance: null,
    }
  },
  computed: {
    chartOption() {
      const xData = this.chartData.xData || []
      const yData = this.chartData.seriesData || []

      return {
        title: {
          text: 'MTTR平均时间(分钟)',
          left: 'left',
          textStyle: {
            color: '#333',
            fontSize: 12,
            fontWeight: 'bold',
          },
        },
        tooltip: {
          trigger: 'axis',
          backgroundColor: 'rgba(0, 0, 0, 0.7)',
          borderWidth: 0,
          textStyle: { color: '#fff' },
          formatter: (params) => {
            return `${params[0].name}<br/>平均 MTTR 时间: ${params[0].value}分钟`
          },
        },
        grid: {
          left: '3%',
          right: '4%',
          bottom: '3%',
          top: '20%',
          containLabel: true,
        },
        xAxis: {
          type: 'category',
          data: xData,
          axisLine: { lineStyle: { color: '#ddd' } },
          axisLabel: { color: '#666', fontSize: 12 },
          interval: function(){
            return xData.length / 10
          }
        },
        yAxis: {
          type: 'value',
          axisLine: { show: false },
          axisTick: { show: false },
          splitLine: { lineStyle: { type: 'dashed', color: '#eee' } },
          axisLabel: { formatter: '{value}', color: '#666' },
        },
        series: [
          {
            type: 'bar',
            data: yData,
            barWidth: '30%',
            itemStyle: { color: '#004EA8', borderRadius: [1, 1, 0, 0] },
          },
        ],
      }
    },
  },
  watch: {
    chartData: {
      handler() {
        this.$nextTick(() => {
          this.updateChart(this.chartOption)
        })
      },
      deep: true,
    },
  },
  mounted() {
    this.initChart()
    if (this.autoResize) {
      window.addEventListener('resize', this.resizeChart)
    }
  },
  beforeDestroy() {
    if (this.chartInstance) this.chartInstance.dispose()
    if (this.autoResize) window.removeEventListener('resize', this.resizeChart)
  },
  methods: {


    initChart() {
      if (!this.$refs.chartRef) return
      if (this.chartInstance) this.chartInstance.dispose()
      this.chartInstance = echarts.init(this.$refs.chartRef)
      this.chartInstance.setOption(this.chartOption)
    },
    updateChart(newOption) {
      if (this.chartInstance && newOption)
        this.chartInstance.setOption(newOption, true)
    },
    resizeChart() {
      if (this.chartInstance) this.chartInstance.resize()
    },
  },
}
</script>
