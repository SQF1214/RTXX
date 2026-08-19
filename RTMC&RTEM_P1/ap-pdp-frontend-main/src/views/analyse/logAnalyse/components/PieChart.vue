<template>
  <div ref="chartRef" style="width: 100%; height: 100%;"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  props: {
    title: { type: String, required: true },
    data: {
      type: Array,
      required: true,
    },
    theme: {
      type: String,
      default: 'blue',
      validator: (val) => ['blue', 'yellow'].includes(val),
    },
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
    data: {
      handler: 'updateChart',
      deep: true,
    },
    theme: 'updateChart',
    title: 'updateChart',
  },
  methods: {
    getThemeColors() {
      if (this.theme === 'blue') {
        return ['#004EA8', '#80A6D3', '#B3CAE5', '#E6EFF7']
      } else if (this.theme === 'yellow') {
        return ['#FEDB00', '#FEE966', '#FFF299', '#FFF9CC']
      }
      return ['#004EA8', '#80A6D3']
    },
    initChart() {
      this.chartInstance = echarts.init(this.$refs.chartRef)
      this.updateChart()
    },
    resizeChart() {
      if (this.chartInstance) this.chartInstance.resize()
    },
    updateChart() {
      if (!this.chartInstance) return

      const colors = this.getThemeColors()
      const total = this.data.reduce((sum, item) => sum + item.value, 0)

      const option = {
        tooltip: {
          trigger: 'item',
          formatter: '{b}: {c} ({d}%)',
        },
        legend: {
          orient: 'vertical',
          bottom: '10px',
          icon: 'roundRect',
          itemWidth: 14,
          itemHeight: 14,
          formatter: (name) => {
            const item = this.data.find((d) => d.name === name)
            if (!item) return name
            const percent = (total===0? 0 : ((item.value / total) * 100).toFixed(1)) + '%'
            return `${item.name}  ${percent}  ${item.value}`
          },
        },
        title: {
          text: this.title,
          left: "center",//对齐方式居中
          top: "115px",//距离顶部
          textStyle: {
            fontSize: 38,
            fontWeight: 'bold',
            fontFamily: 'Barlow-Medium',
            color: '#333',
          },
        },
        series: [
          {
            type: 'pie',
            radius: ['35%', '60%'],
            center: ['50%', '35%'],
            avoidLabelOverlap: true,
            itemStyle: {
              borderWidth: 2,
              borderColor: '#fff',
            },
            labelLine: { show: false },
            data: this.data.map((item, index) => ({
              ...item,
              itemStyle: { color: colors[index % colors.length] },
              label: {
                show: true,
                position: 'inside',
                formatter: '{d}%',
                fontSize: 12,
                fontWeight: 'bold',
                fontFamily: 'Barlow-Medium',
                color: index === 0 ? '#fff' : '#000',
              },
            })),
          },
          {
            type: 'pie',
            radius: ['33%', '33%'],
            center: ['50%', '35%'],
            silent: true,
            label: { show: false },
            data: [
              {
                value: 100,
                itemStyle: {
                  borderWidth: 1,
                  borderType: 'dashed',
                  borderColor: '#E8E8E8',
                  color: 'transparent',
                },
              },
            ],
          },
        ],
      }

      this.chartInstance.setOption(option, true)
    },
  },
}
</script>
