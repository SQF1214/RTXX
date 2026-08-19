<template>
  <div ref="chartRef" style="width: 100%; height: 100%;"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  name: 'ComparePieChart',
  props: {
    higher: { type: Number, required: true }, // 高于
    lower: { type: Number, required: true }, // 低于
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
    higher: 'updateChart',
    lower: 'updateChart',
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
      if (!this.chartInstance) return

      const option = {
        tooltip: {
          trigger: 'item',
        },
        legend: {
          bottom: '10px',
          left: 'center',
          icon: 'circle', // 👈 用圆点表示
        },
        series: [
          {
            name: '锅能耗统计',
            type: 'pie',
            radius: ['40%', '70%'],
            center: ['50%', '40%'],
            avoidLabelOverlap: false,
            label: {
                show: true,
                position: 'inside', // 百分比显示在环外
                formatter: '{d}%'
            },
            emphasis: {
                label: {
                    show: true,
                    fontSize: '16',
                    fontWeight: 'bold'
                }
            },
            data: [
              {
                value: this.higher,
                name: '锅能耗高于均值',
                itemStyle: { color: '#004EA8' },
              },
              {
                value: this.lower,
                name: '锅能耗低于均值',
                itemStyle: { color: '#ADCAEE' },
              },
            ],
          },
        ],
      }

      this.chartInstance.setOption(option)
    },
  },
}
</script>
