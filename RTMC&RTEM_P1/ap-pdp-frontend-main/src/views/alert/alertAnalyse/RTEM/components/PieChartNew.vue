<template>
  <div ref="chartRef" style="width: 100%; height: 100%;"></div>
</template>

<script>
import * as echarts from 'echarts'
import { mapGetters } from 'vuex'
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
    return {
      currentName: null,
      currentIndex: null,
      chartInstance: null,
      updatingLegend: false, // 防止递归
      selectedLegend: null, // 当前选中的 legend
    }
  },
  mounted() {
    this.initChart()
    window.addEventListener('resize', this.resizeChart)
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.resizeChart)
    if (this.chartInstance) this.chartInstance.dispose()
  },

  computed: {
    ...mapGetters(['lan']),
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
    getThemeColors(count) {
      if (this.theme === 'blue') {
        const baseColors = [
          '#004EA8',
          '#336BB8',
          '#5B8FD0',
          '#80A6D3',
          '#A3BEDF',
        ]
        return this.expandColors(baseColors, count)
      } else if (this.theme === 'yellow') {
        const baseColors = ['#FEDB00', '#FEE966', '#FFF299', '#FFF9CC']
        return this.expandColors(baseColors, count)
      }
      return this.expandColors(['#004EA8', '#80A6D3'], count)
    },

    expandColors(baseColors, count) {
      if (count <= baseColors.length) return baseColors.slice(0, count)

      const colors = []
      for (let i = 0; i < count; i++) {
        const base = baseColors[i % baseColors.length]

        // 每轮增加亮度或减淡（使用 HSL 调整亮度）
        const lightenFactor = Math.floor(i / baseColors.length) * 8

        const hsl = this.hexToHsl(base)
        const newLightness = Math.min(hsl.l + lightenFactor, 90)
        colors.push(`hsl(${hsl.h}, ${hsl.s}%, ${newLightness}%)`)
      }
      return colors
    },

    // hex 转 HSL
    hexToHsl(hex) {
      hex = hex.replace(/^#/, '')
      if (hex.length === 3)
        hex = hex
          .split('')
          .map((x) => x + x)
          .join('')
      const r = parseInt(hex.substr(0, 2), 16) / 255
      const g = parseInt(hex.substr(2, 2), 16) / 255
      const b = parseInt(hex.substr(4, 2), 16) / 255

      const max = Math.max(r, g, b),
        min = Math.min(r, g, b)
      let h,
        s,
        l = (max + min) / 2

      if (max === min) {
        h = s = 0
      } else {
        const d = max - min
        s = l > 0.5 ? d / (2 - max - min) : d / (max + min)
        switch (max) {
          case r:
            h = (g - b) / d + (g < b ? 6 : 0)
            break
          case g:
            h = (b - r) / d + 2
            break
          case b:
            h = (r - g) / d + 4
            break
        }
        h = Math.round(h * 60)
        s = Math.round(s * 100)
      }
      l = Math.round(l * 100)
      return { h, s, l }
    },
    
    initChart() {
      this.chartInstance = echarts.init(this.$refs.chartRef)
      this.updateChart()

      // 先移除旧监听，避免重复绑定
      this.chartInstance.off && this.chartInstance.off('legendselectchanged');

      this.chartInstance.on('legendselectchanged', (params) => {
        if (this.updatingLegend) return; // 防止递归触发
        const name = params.name;
        const data = this.data || [];
        if (!data.length) return;

        const option = this.chartInstance.getOption() || {};
        const legendItems = (option.legend && option.legend[0] && option.legend[0].data)
          || (option.legend && option.legend.data)
          || data.map(d => d.name);

        // 强制把 legend 全部设为选中，阻止默认隐藏行为（设置时加 guard）
        const legendSelected = {};
        legendItems.forEach(n => { legendSelected[n] = true; });
        this.updatingLegend = true;
        this.chartInstance.setOption({ legend: { selected: legendSelected } }, false);
        // 延迟解除 guard，避免 setOption 再次触发回调造成递归
        setTimeout(() => { this.updatingLegend = false }, 0);

        const idx = data.findIndex(d => d.name === name);
        if (idx === -1) return;

        // 点击同一项则恢复初始态
        if (this.currentName === name) {
          this.chartInstance.dispatchAction({ type: 'restore' });
          this.chartInstance.dispatchAction({ type: 'hideTip' });
          this.currentName = null;
          this.currentIndex = null;
        } else {
          // 恢复初始态后高亮目标并把其它项调暗
          this.chartInstance.dispatchAction({ type: 'restore' });

          data.forEach((_, i) => {
            if (i === idx) {
              this.chartInstance.dispatchAction({ type: 'highlight', seriesIndex: 0, dataIndex: i });
              this.chartInstance.dispatchAction({ type: 'showTip', seriesIndex: 0, dataIndex: i });
            } else {
              this.chartInstance.dispatchAction({ type: 'downplay', seriesIndex: 0, dataIndex: i });
            }
          });

          this.currentName = name;
          this.currentIndex = idx;
        }

        this.updateChart()

        this.$emit('legend-click', name);
      })
    },

    resizeChart() {
      if (this.chartInstance) this.chartInstance.resize()
    },
    updateChart() {
      if (!this.chartInstance) return
      const colors = this.getThemeColors(this.data.length)
      if(this.currentIndex || this.currentIndex===0){
        colors[this.currentIndex] = '#FEDB00'
      }
      const total = this.data.reduce((sum, item) => sum + item.value, 0)
      const totalValue = this.data.reduce((sum, item) => sum + item.value, 0)
      const option = {
        legend: {
          type: 'scroll',
          orient: 'vertical',
          right: '5%',
          top: '15%',
          height: '70%',
          icon: 'roundRect',
          itemWidth: 20,
          itemHeight: 20,
          pageIconSize: 12,
          pageTextStyle: { color: '#333' },
          formatter: (name) => {
            const item = this.data.find((d) => d.name === name)
            if (!item) return name

            const maxLen = 12
            let shortName = item.name
            if (shortName.length > maxLen) {
              shortName = shortName.substring(0, maxLen) + '...'
            }

            const percent = ((item.value / total) * 100).toFixed(1) + '%'
            return `{name|${shortName}}{percent|${percent}}{value|${
              item.value
            }}`
          },
          data: this.data.map((item) => item.name),
          textStyle: {
            rich: {
              name: { fontSize: 14, color: '#333', width: 150, align: 'left' },
              percent: {
                fontSize: 14,
                fontWeight: 'bold',
                color: '#333',
                width: 40,
                align: 'center',
              },
              value: {
                fontSize: 14,
                fontWeight: 'bold',
                color: '#004EA8',
                width: 40,
                align: 'right',
              },
            },
          },
        },

        tooltip: {
          trigger: 'item',
          formatter: (params) => {
            const percent = ((params.value / total) * 100).toFixed(1) + '%'
            return `${params.name}<br/>数量: ${params.value} (${percent})`
          },
        },
        graphic: [
          {
            type: 'text',
            style: {
              text: `{total|${totalValue}}\n\n{alert|总报警数}`,
              fill: '#000',
              rich: {
                total: {
                  fontFamily: 'Barlow-Medium',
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
            // 居中
            left: this.lan=='zh'?'20%':'17%',
            top: 'center',
            z: 10,
          },
        ],
        series: [
          {
            type: 'pie',
            radius: ['30%', '55%'],
            center: ['25%', '50%'],
            avoidLabelOverlap: true,
            itemStyle: {
              borderWidth: 2,
              borderColor: '#fff',
            },
             emphasis: {
              itemStyle: {
                shadowBlur: 10,
                shadowOffsetX: 0,
                shadowColor: 'rgba(0, 0, 0, 0.5)'
              }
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
            radius: ['27%', '27%'],
            center: ['25%', '50%'],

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
