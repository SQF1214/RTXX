<template>
  <div ref="chartRef" style="width: 100%; height: 100%;"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  props: {
    data: {
      type: Array,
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
    data: {
      handler: 'updateChart',
      deep: true,
    },
  },

  computed: {
    newData() {
      return this.data.sort((a, b) => a.value - b.value).slice(0, 10)
    }
  },

  methods: {
    initChart() {
      this.chartInstance = echarts.init(this.$refs.chartRef)
      this.updateChart()
    },
    resizeChart() {
      if (this.chartInstance) this.chartInstance.resize()
    },

    // initData
    initData(){
      let data = [...this.newData]
      let barData = []
      data.forEach((item, index) => {
        barData.push({
          value: item.value,
          itemStyle: { color: '#004EA8' },
          label: {
            show: true,
            position: 'insideRight',
            formatter: `{c}`,
            color: '#fff',
            fontWeight: 'bold',
          },
        })
      })
      return barData
    },

    updateChart() {
      if (!this.chartInstance) return
      const yData = this.newData.map((item) => item.name)

      const option = {
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          formatter: (params) => {
            return `${params[0].name}<br/>数量: ${params[0].value}`
          },
        },
        grid: {
          left: '2%',
          right: '5%',
          top: '3%',
          bottom: '3%',
          containLabel: true,
        },
        xAxis: {
          type: 'value',
          axisLine: { show: false },
          axisTick: { show: false },
          splitLine: { lineStyle: { type: 'dashed', color: '#eee' } },
        },
        yAxis: {
          type: 'category',
          data: yData,
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#333', fontSize: 12 },
        },
        series: [
          {
            type: 'bar',
            data: this.initData(),
            barWidth: 20,
          },
        ],
      }

      this.chartInstance.setOption(option, true)
    },
  },
}
</script>
