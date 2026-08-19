<template>
  <div class="progress-container" :style="{ height: height }">
    <div v-if="processedData.length > 0" class="progress-list">

      <!-- 自定义 Tooltip 组件 -->
      <div v-if="isTooltipVisible" class="custom-tooltip">
        <div class="tooltip-content">
          <div v-for="(s, idx) in currentHoverSeries" :key="idx" class="tooltip-item">
            <span class="color-badge" :style="{ backgroundColor: s.color }"></span>
            {{ s.name }}: {{ s.value }}
          </div>
        </div>
      </div>

      <div class="progress-box flex" v-for="(item, index) in processedData" :key="index">
        <div class="iconWrap flex-center">
          {{ index + 1 }}
        </div>
        <div class="content">
          <div class="info">
            <div class="main-info">
              <span class="label">{{ item.date }}</span>
              <span class="label"></span>
              -
              <span class="label">{{ item.name }}({{ item.id }})</span>
            </div>
          </div>
          <div class="multi-progress-container">
            <div
              v-for="(series, seriesIndex) in item.series"
              :key="seriesIndex"
              class="series-progress"
              :style="{
                width: `${series.percentage}%`,
                backgroundColor: series.color || getColorBySeriesName(series.step)
              }"
              @mouseenter="handleSeriesHover(series, item.series, $event)"
              @mouseleave="hideTooltip"
            ></div>
          </div>
          <div class="total-value" v-if="showTotal">
            总计: {{ calculateItemTotal(item) }}
          </div>
        </div>
      </div>
    </div>
    <div v-else class="nodata">
      <h3>无数据</h3>
    </div>
  </div>
</template>

<script>
export default {
  name: 'RankProgressChart',
  props: {
    chartData: {
      type: Object,
      required: true,
      default: () => ({ yAxisData: [], series: [] })
    },
    height: {
      type: String,
      default: '300px'
    },
    showTotal: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      isTooltipVisible: false,
      tooltipStyle: {},
      currentHoverSeries: [],
      tooltipOffset: { x: 10, y: 10 },
      // 定义报警类型颜色映射
      alarmColors: {
        '1': '#004EA8',
        '2': '#ADCAEE',
        '3': '#FEDB00'
      }
    };
  },
  computed: {
    processedData() {
      const { yAxisData, series, date, ids } = this.chartData;
      let total = 0
      series.forEach(item=>{
        total += item.data[0]
      })

      if (!yAxisData || !series || yAxisData.length === 0) {
        return [];
      }

      // 使用系列名称获取对应颜色
      const seriesWithColor = series.map((s, index) => ({
        ...s,
        color: s.color || this.getColorBySeriesName(s.step)
      }));

      return yAxisData.map((name, index) => {
        const seriesValues = seriesWithColor.map(s => ({
          name: s.name,
          value: s.data[index] || 0,
          color: s.color,
          date: date[index],
        }));

        const totalPerRow = seriesValues.reduce((sum, s) => sum + s.value, 0);

        return {
          id: ids[index] || '',
          date: date[index],
          name,
          series: seriesValues.map(s => ({
            ...s,
            percentage: total > 0 ? (s.value / total) * 100 : 0
          }))
        };
      }).sort((a, b) => {
        const totalA = a.series.reduce((sum, s) => sum + s.value, 0);
        const totalB = b.series.reduce((sum, s) => sum + s.value, 0);
        return totalB - totalA;
      });
    }
  },
  methods: {
    // 根据系列名称获取颜色
    getColorBySeriesName(seriesName) {
      return this.alarmColors[seriesName] || this.getDefaultColor(seriesName);
    },
    
    // 备用默认颜色方案
    getDefaultColor(seriesName) {
      // 使用字符串的哈希值生成颜色，确保相同名称总是相同颜色
      let hash = 0;
      for (let i = 0; i < seriesName.length; i++) {
        hash = seriesName.charCodeAt(i) + ((hash << 5) - hash);
      }
      
      const colors = ['#36A2EF', '#FF6B6B', '#34C759', '#FF9500', '#5856D6', '#004EA8', '#ADCAEE', '#FEDB00'];
      return colors[Math.abs(hash) % colors.length];
    },
    
    calculateItemTotal(item) {
      return item.series.reduce((sum, s) => sum + s.value, 0);
    },

    calcTime(totalMinutes){
      // 计算天数
      const days = Math.floor(totalMinutes / 1440).toFixed(0);
      // 计算剩余的分钟数
      let remainingMinutes = totalMinutes % 1440;
      // 计算小时数
      const hours = Math.floor(remainingMinutes / 60).toFixed(0);
      // 计算剩余的分钟数
      const minutes = (remainingMinutes % 60).toFixed(1);
  
      return { days, hours, minutes };
    },

    handleSeriesHover(seriesItem, allSeries, event) {
      let all = 0
      this.currentHoverSeries = JSON.parse(JSON.stringify(allSeries));
      this.currentHoverSeries.forEach(item => {
        all+=item.value
        const result = this.calcTime(item.value);
        item.value = `${result.days}天 ${result.hours}小时 ${result.minutes}分钟`
      });
      if(this.currentHoverSeries.length > 1){
        const result = this.calcTime(all);
        this.currentHoverSeries.push({
          name: '总计',
          value: `${result.days}天 ${result.hours}小时 ${result.minutes}分钟`,
          color: '#004EA8'
        })
      }
      
      this.showTooltip(event)
    },

    showTooltip(event) {
      this.isTooltipVisible = true;
      
      this.$nextTick(() => {
        const tooltipWidth = 160;
        const tooltipHeight = 80;

        let x = event.pageX + this.tooltipOffset.x;
        let y = event.pageY + this.tooltipOffset.y;
        
        if (x + tooltipWidth > window.innerWidth) {
          x = event.pageX - tooltipWidth - this.tooltipOffset.x;
        }
        
        if (y + tooltipHeight > window.innerHeight) {
          y = event.pageY - tooltipHeight - this.tooltipOffset.y;
        }

        this.tooltipStyle = {
          left: event.offsetX + 'px',
          top: event.offsetY + 'px',
          opacity: 1,
          position: 'absolute'
        };
      });
    },
    hideTooltip() {
      this.isTooltipVisible = false;
    }
  }
};
</script>

<style lang="scss" scoped>
.progress-container {
  padding: 0 10px;
  overflow-y: auto;
}

.progress-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  position: relative;
}

.progress-box {
  height: 60px;
  background: rgba(0, 78, 168, 0.03);
  border-radius: 8px;
  padding: 10px 0;
  display: flex;

  .iconWrap {
    flex-basis: 30px;
    height: 18px;
    background: #004ea8; /* 使用报警确认颜色 */
    border-radius: 0px 4px 4px 0px;
    margin-right: 20px;
    color: white;
    font-size: 12px;
    display: flex;
    justify-content: center;
    align-items: center;
    flex-shrink: 0;
  }

  .content {
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: space-between;

    .info {
      display: flex;
      margin-bottom: 5px;
      flex-wrap: wrap;

      .main-info {
        margin-right: 15px;

        .label {
          font-size: 12px;
          font-weight: 500;
          color: #333;
        }
      }
    }

    .multi-progress-container {
      width: 95%;
      height: 8px;
      display: flex;
      background-color: #f0f0f0;
      border-radius: 4px;
      overflow: hidden;
      position: relative;

      .series-progress {
        height: 100%;
        transition: width 0.3s ease;
        cursor: pointer;

        &:first-child {
          border-top-left-radius: 4px;
          border-bottom-left-radius: 4px;
        }

        &:last-child {
          border-top-right-radius: 4px;
          border-bottom-right-radius: 4px;
        }
      }
    }

    .total-value {
      font-size: 11px;
      color: #666;
      margin-top: 4px;
      text-align: right;
    }
  }
}

.nodata {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;

  h3 {
    font-size: 14px;
    color: #999;
  }
}

.flex {
  display: flex;
}

.flex-center {
  display: flex;
  justify-content: center;
  align-items: center;
}

.custom-tooltip {
  position: absolute;
  left: 10px;
  top: 10px;
  background-color: #333;
  color: #fff;
  padding: 8px 12px;
  border-radius: 4px;
  font-size: 12px;
  line-height: 1.4;
  z-index: 100000;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  pointer-events: none;
  transition: opacity 0.2s ease;
  max-width: 200px;
  // height: 150px !important;

  .tooltip-content {
    text-align: left;
  }

  .tooltip-item {
    display: flex;
    align-items: center;
    margin-bottom: 4px;
  }

  .color-badge {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    margin-right: 6px;
    flex-shrink: 0;
  }

  .tooltip-total {
    margin-top: 4px;
    padding-top: 4px;
    border-top: 1px solid #555;
    font-weight: bold;
  }
}
</style>