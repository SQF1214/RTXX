<template>
  <div ref="chartRef" :style="{ width: '100%', height: '170px' }"></div>
</template>

<script>
import * as echarts from 'echarts';

export default {
  name: 'TrendChart',
  props: {
    chartData: {
      type: Array,
      required: true
    },
    cycleType: {
      type: String,
      default: 'day',
      validator: value => ['day', 'week', 'month'].includes(value)
    },
    autoResize: {
      type: Boolean,
      default: true
    },
    barColor: {
      type: String,
      default: '#004EA8'
    }
  },
  data() {
    return {
      chartInstance: null
    };
  },
  computed: {
    chartOption() {
      const isDay = this.cycleType === 'day';
      const isWeek = this.cycleType === 'week';
      const isMonth = this.cycleType === 'month';

      // 提取x轴和y轴数据
      const xData = this.chartData.map(item => item.label);
      const yData = this.chartData.map(item => item.value);

      return {
        title: {
          text: '报警趋势',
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
            return `${params[0].name}<br/>报警次数: ${params[0].value}次`;
          }
        },
        grid: {
          left: '10',
          right: '0',
          bottom: '0',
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
            fontSize: 12,
            interval: isWeek ? 0 : 'auto',
            formatter: (value) => {
              if (this.cycleType === 'day') {
                return value;
              } else if (this.cycleType === 'week') {
                const parts = value.split('-');
                if (parts.length > 1) {
                  return `${parts[1]}周`;
                }
                return value + '周';
              } else if (this.cycleType === 'month') {
                const parts = value.split('-');
                if (parts.length > 1) {
                  return `${parseInt(parts[1])}月`;
                }
                return value + '月';
              }
              return value;
            }
          }
        },
        yAxis: {
          type: 'value',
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
            formatter: '{value}次',
            color: '#666'
          }
        },
        series: [
          {
            name: '报警次数',
            type: 'bar',
            data: yData,
            barWidth: isDay ? '15' : isWeek ? '25' : '20',
            itemStyle: {
              color: this.barColor,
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
    },
    cycleType: {
      handler(newType) {
        this.$nextTick(() => {
          this.updateChart(this.chartOption);
        });
      }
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

      if (this.chartInstance) {
        this.chartInstance.dispose();
      }

      this.chartInstance = echarts.init(this.$refs.chartRef);
      this.chartInstance.setOption(this.chartOption);
    },
    updateChart(newOption) {
      if (this.chartInstance && newOption) {
        this.chartInstance.setOption(newOption, true);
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