<template>
  <div ref="chartRef" :style="{ width: width, height: height }"></div>
</template>

<script>
import * as echarts from 'echarts';
import dictMap from '@/assets/lang/dict.js'
import { mapGetters } from 'vuex'
export default {
  name: 'PieChart',
  props: {
    rawChartData: {
      type: Array,
      default: () => []
    },
    options: {
      type: Object,
      default: () => ({})
    },
    width: {
      type: String,
      default: '100%'
    },
    height: {
      type: String,
      default: '300px'
    },
    autoResize: {
      type: Boolean,
      default: true
    },
    theme: {
      type: String,
      default: 'blue',
      validator: (val) => ['blue', 'yellow'].includes(val),
    }
  },
  data() {
    return {
      chartInstance: null,
      currentName: null,
      currentIndex: null,
    };
  },
  computed: {
    ...mapGetters(['lan']),
    formattedChartData() {
      return this.rawChartData.map(item => ({
        name:  item.equipmentPartName,
        value: item.total
      }));
    },
    totalValue() {
      return this.formattedChartData.reduce((sum, item) => sum + item.value, 0);
    },
    chartOption() {
      const total = this.totalValue || 0;
      const colors = this.getThemeColors(this.formattedChartData.length);
      if(this.currentIndex || this.currentIndex===0){
        colors[this.currentIndex] = '#FEDB00'
      }

      const baseOption = {
        tooltip: {
          trigger: 'item',
          formatter: (params) => {
            const percent = ((params.value / total) * 100).toFixed(1) + '%';
            return `${params.name}<br/>数量: ${params.value} (${percent})`;
          }
        },
        legend: {
          type: 'scroll',
          orient: 'vertical',
          right: '0',
          top: '10%',
          height: '70%',
          icon: 'roundRect',
          itemWidth: 20,
          itemHeight: 20,
          pageIconSize: 12,
          pageTextStyle: { color: '#333' },
          formatter: (name) => {
            const item = this.formattedChartData.find((d) => d.name === name);
            if (!item) return name;
            const newName = dictMap[item.name][this.lan]
            const maxLen = 18;
            let shortName = newName;
            if (shortName.length > maxLen) {
              shortName = shortName.substring(0, maxLen) + '...';
            }
            const percent = ((item.value / total) * 100).toFixed(1) + '%';
            return `{name|${shortName}}{percent|${percent}}{value|${item.value}}`;
          },
          data: this.formattedChartData.map(item => item.name),
          textStyle: {
            rich: {
              name: { fontSize: 14, color: '#333', width: 180, align: 'left' },
              percent: { fontSize: 14, fontWeight: 'bold', color: '#333', width: 40, align: 'center' },
              value: { fontSize: 14, fontWeight: 'bold', color: '#004EA8', width: 40, align: 'right' },
            },
          },
        },
        graphic: [
          {
            type: 'text',
            left: this.lan=='zh'?'25%':'21%',
            top: 'center',
            style: {
              text: `{total|${total}}\n\n{alert|总报警数}`,
              fill: '#000',
              rich: {
                total: {
                  fontSize: 28,
                  fontWeight: 'bold',
                  fill: '#000',
                  align: 'center',
                },
                alert: {
                  fontSize: 16,
                  fontWeight: 'normal',
                  fill: '#7D7D7D',
                  align: 'center',
                },
              },
            },
            z: 10,
          },
        ],
        series: [
          {
            name: '报警分布',
            type: 'pie',
            radius: ['40%', '70%'],
            center: ['30%', '50%'],
            avoidLabelOverlap: false,
            itemStyle: {
              borderRadius: 10,
              borderColor: '#fff',
              borderWidth: 2
            },
            label: {
              show: true,
              position: 'inside',
              formatter: '{d}%',
              fontSize: 12,
              fontWeight: 'bold',
              color: '#000'
            },
            emphasis: {
              label: {
                show: true,
                fontSize: '18',
                fontWeight: 'bold',
                formatter: '{b}\n{c} ({d}%)'
              },
              itemStyle: {
                shadowBlur: 10,
                shadowOffsetX: 0,
                shadowColor: 'rgba(0, 0, 0, 0.5)'
              }
            },
            labelLine: {
              show: false
            },
            data: this.formattedChartData.map((item, index) => ({
              ...item,
              itemStyle: {
                color: colors[index % colors.length]
              }
            }))
          },
          {
            type: 'pie',
            radius: ['37%', '37%'],
            center: ['30%', '50%'],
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
          }
        ]
      };

      return Object.assign(baseOption, this.options);
    }
  },
  watch: {
    chartOption: {
      handler(newOption) {
        this.updateChart(newOption);
      },
      deep: true
    },
    rawChartData: {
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
      this.chartInstance.off('legendselectchanged');
      this.chartInstance.dispose();
      this.chartInstance = null;
    }
    if (this.autoResize) {
      window.removeEventListener('resize', this.resizeChart);
    }
  },
  methods: {
    getThemeColors(count) {
      if (this.theme === 'blue') {
        const baseColors = [
          '#004EA8',
          '#336BB8',
          '#5B8FD0',
          '#80A6D3',
          '#A3BEDF',
        ];
        return this.expandColors(baseColors, count);
      } else if (this.theme === 'yellow') {
        const baseColors = ['#FEDB00', '#FEE966', '#FFF299', '#FFF9CC'];
        return this.expandColors(baseColors, count);
      }
      return this.expandColors(['#004EA8', '#80A6D3'], count);
    },
    expandColors(baseColors, count) {
      if (count <= baseColors.length) return baseColors.slice(0, count);

      const colors = [];
      for (let i = 0; i < count; i++) {
        const base = baseColors[i % baseColors.length];
        const hsl = this.hexToHsl(base);
        const newLightness = Math.min(hsl.l + Math.floor(i / baseColors.length) * 8, 90);
        colors.push(`hsl(${hsl.h}, ${hsl.s}%, ${newLightness}%)`);
      }
      return colors;
    },
    hexToHsl(hex) {
      hex = hex.replace(/^#/, '');
      if (hex.length === 3) {
        hex = hex.split('').map(x => x + x).join('');
      }

      const r = parseInt(hex.substr(0, 2), 16) / 255;
      const g = parseInt(hex.substr(2, 2), 16) / 255;
      const b = parseInt(hex.substr(4, 2), 16) / 255;

      const max = Math.max(r, g, b);
      const min = Math.min(r, g, b);
      let h, s, l = (max + min) / 2;

      if (max === min) {
        h = s = 0;
      } else {
        const d = max - min;
        s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
        switch (max) {
          case r:
            h = (g - b) / d + (g < b ? 6 : 0);
            break;
          case g:
            h = (b - r) / d + 2;
            break;
          case b:
            h = (r - g) / d + 4;
            break;
        }
        h = Math.round(h * 60);
        s = Math.round(s * 100);
      }
      l = Math.round(l * 100);
      return { h, s, l };
    },
    initChart() {
      if (!this.$refs.chartRef) return;

      if (this.chartInstance) {
        this.chartInstance.dispose();
      }

      this.chartInstance = echarts.init(this.$refs.chartRef);
      this.chartInstance.setOption(this.chartOption);

      // 先移除旧监听，避免重复绑定
      this.chartInstance.off && this.chartInstance.off('legendselectchanged');

      this.chartInstance.on('legendselectchanged', (params) => {
        const name = params.name;
        const data = this.formattedChartData || [];
        if (!data.length) return;

        const option = this.chartInstance.getOption() || {};
        const legendItems = (option.legend && option.legend[0] && option.legend[0].data)
          || (option.legend && option.legend.data)
          || data.map(d => d.name);

        // 防止 ECharts 默认把未选中项隐藏：强制把 legend 全设为选中
        const legendSelected = {};
        legendItems.forEach(n => { legendSelected[n] = true; });
        this.chartInstance.setOption({ legend: { selected: legendSelected } }, false);

        const idx = data.findIndex(d => d.name === name);
        if (idx === -1) return;

        // 点击同一项则恢复初始态
        if (this.currentName === name) {
          this.currentName = null;
          this.currentIndex = null;
        } else {
          this.currentIndex = this.formattedChartData.findIndex(item=>item.name == name)
          this.currentName = name;
        }

        this.$emit('legendSelectChanged', { selected: this.currentName });
      });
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