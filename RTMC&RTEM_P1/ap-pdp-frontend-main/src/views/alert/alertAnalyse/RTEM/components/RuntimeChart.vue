<template>
  <div ref="chartRef" :style="{ width: '100%', height: '140px' }"></div>
</template>

<script>
import * as echarts from 'echarts';

export default {
  name: 'RuntimeChart',
  props: {
    chartData: {
      type: Array,
      required: true
    },
    chartType: {
      type: String,
      required: true,
      validator: value => ['runtime', 'downtime'].includes(value)
    },
    cycleType: {
      type: String,
      default: 'day',
      validator: value => ['day', 'month'].includes(value)
    },
    autoResize: {
      type: Boolean,
      default: true
    }
  },
  data() {
    return {
      chartInstance: null
    };
  },
  computed: {
    chartOption() {
      const isRuntime = this.chartType === 'runtime';
      const isDay = this.cycleType === 'day';

      const xData = this.chartData.map(item => isDay ? (item.hour || item.day) : item.day);
      const yData = this.chartData.map(item => item.value);

      return {
        title: {
          text: isRuntime ? '运行时间趋势' : '小停机次数趋势',
          left: 'left',
          textStyle: {
            color: '#333',
            fontSize: 12,
            fontWeight: 'bold'
          }
        },
        tooltip: {
          trigger: 'axis',
          backgroundColor: 'rgba(0, 0, 0, 0.7)',
          borderWidth: 0,
          textStyle: {
            color: '#fff'
          },
          formatter: (params) => {
            return `${params[0].name}<br/>${isRuntime ? '运行率' : '停机次数'}: ${params[0].value}${isRuntime ? '%' : '次'}`;
          }
        },
        grid: {
          left: '3%',
          right: '4%',
          bottom: '3%',
          top: '20%',
          containLabel: true
        },
        xAxis: {
          type: 'category',
          data: xData,
          axisLine: {
            lineStyle: {
              color: '#ddd'
            }
          },
          axisLabel: {
            color: '#666',
            fontSize: 12
          }
        },
        yAxis: {
          type: 'value',
          min: isRuntime ? 0 : undefined,
          max: isRuntime ? 100 : undefined,
          axisLine: {
            show: false
          },
          axisTick: {
            show: false
          },
          splitLine: {
            lineStyle: {
              type: 'dashed',
              color: '#eee'
            }
          },
          axisLabel: {
            formatter: isRuntime ? '{value}%' : '{value}',
            color: '#666'
          },
          name: '',
        },
        series: [
          {
            name: isRuntime ? '运行率' : '停机次数',
            type: 'bar',
            data: yData,
            barWidth: isDay ? '15%' : '20%',
            itemStyle: {
              color: isRuntime ? '#004EA8' : '#ADCAEE',
              borderRadius: [3, 3, 0, 0]
            }
          }
        ]
      };
    }
  },
  watch: {
    chartOption: {
      handler(newOption) {
        this.updateChart(newOption);
      },
      deep: true
    },
    chartData: {
      handler() {
        this.$nextTick(() => {
          this.updateChart(this.chartOption);
        });
      },
      deep: true
    }
  },
  mounted() {
    this.initChart();
    if (this.autoResize) {
      window.addEventListener('resize', this.resizeChart);
    }
  },
  beforeDestroy() {
    if (this.chartInstance) {
      this.chartInstance.dispose();
      this.chartInstance = null;
    }
    if (this.autoResize) {
      window.removeEventListener('resize', this.resizeChart);
    }
  },
  methods: {
    initChart() {
      if (!this.$refs.chartRef) return;

      // 销毁旧的实例，避免重复初始化[3](@ref)
      if (this.chartInstance) {
        this.chartInstance.dispose();
      }

      // 创建新的 ECharts 实例
      this.chartInstance = echarts.init(this.$refs.chartRef);

      // 设置初始配置
      this.chartInstance.setOption(this.chartOption);
    },
    updateChart(newOption) {
      if (this.chartInstance && newOption) {
        this.chartInstance.setOption(newOption, true); // true 表示合并更新[3](@ref)
      }
    },
    resizeChart() {
      if (this.chartInstance) {
        this.chartInstance.resize();
      }
    }
  }
};
</script>