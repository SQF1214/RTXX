<template>
  <div ref="chartRef" style="width: 100%; height: 100%;"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  name: 'BarChart',
  props: {
    seriesData: { type: Array, required: true },
    seriesNames: { type: Array, required: true },
    xLabels : { type: Array, default: () => [] },
    dateType: { type: String, default: 'day' },
    name: { type: String, default: '' },
    left: { type: Number, default: 0 },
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
    seriesData: 'updateChart',
    seriesNames: 'updateChart',
    dateType: 'updateChart',
  },
  methods: {
    initChart() {
      this.chartInstance = echarts.init(this.$refs.chartRef)
      this.updateChart()
    },
    resizeChart() {
      if (this.chartInstance) this.chartInstance.resize()
    },
    getXAxisLabels() {
      if (this.dateType === 'day') {
        // 00:00 至 17:00 共 18 个
        return Array.from(
          { length: 18 },
          (_, i) => i.toString().padStart(2, '0') + ':00'
        )
      } else if (this.dateType === 'month') {
        // 1日 到 15日
        return Array.from({ length: 15 }, (_, i) => `${i + 1}日`)
      }
      return []
    },
    updateChart() {
      if (!this.chartInstance) return

      // 定义颜色
      const colors = ['#004EA8', '#FEDB00']

      const series = this.seriesNames.map((name, idx) => {
        return {
          name,
          type: idx==0?'bar':'line',
          barWidth: '30%',
          data: this.seriesData[idx] || [],
          yAxisIndex: idx,
          itemStyle: {
            color: colors[idx] || colors[0], // 单条时默认深蓝
          },
          valueFormatter: function(val) {
            return val.toFixed(3);
          }
        }
      })

      const option = {
        tooltip: { 
          trigger: 'item', 
          position: 'top'
        },
        grid: {
          left: 10,
          right: 5,
          bottom: 10,
          top: 20,
          containLabel: true,
        },
        legend: {
          top: '-5%',
          right: '0',
          itemWidth: 14, // 圆点宽
          itemHeight: 14, // 圆点高
          itemGap: 10, // 图例项之间的间距
          textStyle: {
            fontSize: 12, // 文字大小
          },
          x: 'left',
        },
        xAxis: {
          type: 'category',
          data: this.xLabels,
          axisLabel: {
            interval: 2,
            formatter: function(value) {
              // 将空格替换为换行
              return value.replace(/\s+/g, '\n')
            }
          },
          axisTick: { show: false }, // 去掉刻度线
        },
        yAxis: [{ 
          type: 'value', 
          name: this.name,
          axisLabel: {
            formatter: function (value, index) {
                // 假设我们想要所有标签都是5个字符宽，不足部分用空格填充
                return String(value).padEnd(5, ' ');
            }
          },
          nameTextStyle: {
            color: '#000000',
            fontSize: 13,
            padding: [0, 0, 0, this.left]
          },
          position: 'right',
          nameGap: 5,
          interval: (value) => value.max / 6,
        },
        { 
          axisLabel: {
            textStyle: {
              width: 50 // set fixed width for tick labels
            }
          },
          
          type: 'value', 
          position: 'left',
          nameGap: 5,
          splitNumber: 3,
        
        }],
        series,
      }

      this.chartInstance.setOption(option)
    },
  },
}
</script>
