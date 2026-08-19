<template>
  <div ref="chartRef" :style="{ width: '100%', height: height }"></div>
</template>

<script>
import * as echarts from 'echarts';
import { shallowRef } from 'vue'; // 如果需要使用shallowRef

export default {
  name: 'RankChart',
  props: {
    chartData: {
      type: Object,
      required: true
    },
    height: {
      type: String,
      default: '100%'
    },
    autoResize: {
      type: Boolean,
      default: true
    }
  },
  data() {
    return {
      chartInstance: null // 使用普通变量存储ECharts实例
    };
  },
  computed: {
    chartOption() {
      return {
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'shadow'
          },
          backgroundColor: 'rgba(0, 0, 0, 0.7)',
          textStyle: {
            color: '#fff'
          }
        },
        legend: {
          data: this.chartData.series?.map(s => s.name) || [],
          right: '10px',
          textStyle: {
            color: '#666'
          }
        },
        grid: {
          left: '3%',
          right: '4%',
          bottom: '3%',
          containLabel: true
        },
        xAxis: {
          type: 'value',
          axisLine: {
            show: true,
            lineStyle: {
              color: '#999'
            }
          },
          splitLine: {
            show: true,
            lineStyle: {
              type: 'dashed',
              color: '#eee'
            }
          }
        },
        yAxis: {
          type: 'category',
          data: this.chartData.yAxisData || [],
          axisLine: {
            lineStyle: {
              color: '#ddd'
            }
          },
          axisLabel: {
            color: '#666'
          }
        },
        series: this.chartData.series || []
      };
    }
  },
  watch: {
    chartData: {
      handler() {
        if (this.chartInstance) {
          this.updateChart();
        }
      },
      deep: true
    }
  },
  mounted() {
    this.$nextTick(() => {
      this.initChart();
    });
    
    if (this.autoResize) {
      window.addEventListener('resize', this.resizeChart);
    }
  },
  beforeUnmount() {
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
      if (!this.$refs.chartRef) {
        console.error('Chart container not found');
        return;
      }
      
      try {
        this.chartInstance = echarts.init(this.$refs.chartRef);
        this.updateChart();
      } catch (error) {
        console.error('Failed to initialize chart:', error);
      }
    },
    updateChart() {
      if (!this.chartInstance) return;
      
      try {
        this.chartInstance.setOption(this.chartOption, true);
      } catch (error) {
        console.error('Failed to set chart options:', error);
      }
    },
    resizeChart() {
      if (this.chartInstance) {
        try {
          this.chartInstance.resize();
        } catch (error) {
          console.error('Failed to resize chart:', error);
        }
      }
    }
  }
};
</script>