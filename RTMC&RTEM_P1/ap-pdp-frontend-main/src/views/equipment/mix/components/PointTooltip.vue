<template>
  <transition name="fade">
    <div class="point-tooltip" v-if="isShow" :class="{ 'normal-current': isCurrent }" :style="{
      left: `${position.x}px`,
      top: `${position.y - ((point?.alarmItems?.length || 0) + (point?.latestData?.length || 0) - 2) * 20 }px`,
      background: statusBackground,
      border: statusBorder,
      '--border-color': statusBorderColor
    }">
      <div class="tooltip-content">
        <!-- 告警数据 -->
        <template v-if="point.alarmItems?.length > 0">
          <div v-for="(item, index) in point.alarmItems" :key="item.key" class="alarm-item">
            <span class="alarm-value" :class="{ 'normal': point.level == 1, 'warn': point.level == 2 }">{{ getValue(item.value, item.key) }} <span class="unit">{{ getUnit(item.key) }}</span> </span>
          </div>
         </template>
        <div v-if="!isCurrent && point.alarmItems.length === 0" class="alarm-item">
          <span class="alarm-value">无报警数据</span>
        </div>

        <!-- 实时数据 -->
        <div v-for="(item, index) in point.latestData" :key="item.id" class="realtime-item">
          <span class="realtime-value">{{ getValue(item.value) }} <span class="unit">{{ getUnit(item.dataPointId) }}</span> </span>
        </div>
      </div>
    </div>
  </transition>
</template>

<script>
export default {
  name: 'PointTooltip',
  props: {
    point: {
      type: Object,
      required: true
    },
    position: {
      type: Object,
      required: true
    },
    isCurrent: {
      type: Boolean,
      default: false
    }
  },
  computed: {

    isShow() {
      if(this.isCurrent){
        if(this.point.level || this.point?.latestData?.length){
          return true
        }
      }
      if(!this.isCurrent && this.point.level){
        return true
      }
      return false
    },
    statusBackground() {
      const statusColorMap = {
        1: '#FFEFD1', // 警告
        2: '#FFD3D1'  // 严重
      };
      return statusColorMap[this.point.level] || '#E3FFBD';
    },
    statusBorderColor() {
      const statusBorderColorMap = {
        1: '#F68621', // 警告
        2: '#DC362E'  // 严重
      };
      return statusBorderColorMap[this.point.level] || 'green';
    },
    statusBorder() {
      return `1px solid ${this.statusBorderColor}`;
    }
  },

  methods: {

     getValue(value, key){
      // 特殊处理锅号
      if(key === 'potNumber'){
        return Number(value).toFixed(0)
      }
      if(Number(value).toFixed(3) === 'NaN'){
        return value
      }
      return Number(value).toFixed(3)
    },

    getUnit(id) {
      if (id === null || id === undefined) return ''
      const s = String(id)
      const up = s.toUpperCase()

      const UNIT_RULES = [
        { re: /PRESSURE/, unit: 'Bar' },
        { re: /UNBALANCE/, unit: '%' },
        { re: /CURRENT|(^|\W)I(\b|$)/, unit: 'A' },
        { re: /(^|[^A-Z])(V|VA|VB|VC)([^A-Z]|$)/, unit: 'V' },
        { re: /HUMIDITY|HUM|-HUM|-HUMIDITY/, unit: '%' },
        { re: /TEMP|TEMPERATURE/, unit: '℃' },
        { re: /\bKWH\b|ENERGY/, unit: 'kwh' },
        { re: /FLOWRATE|FLOW_RATE|FLOWRATE|CFM/, unit: 'CFM' },
        { re: /(^|-)CA($|[^A-Z])|-CA/, unit: 'CF' },
        { re: /TCUTOTAL|TOTAL.*TCU|-TCUTOTAL/, unit: 't' },
        { re: /TCU($|[^A-Z])|TCU\/H|TCU_HOUR/, unit: 't/hour' }
      ]

      for (const item of UNIT_RULES) {
        if (item.re.test(up)) return item.unit
      }
      return ''
    }
  }
};
</script>

<style lang="scss" scoped>
.point-tooltip {
  position: absolute;
  /* min-width: 160px; */
  /* max-width: 300px; */
  width: 130px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  z-index: 1000;
  pointer-events: auto;
  padding: 2px;
  transform: translateX(-50%);
  &.normal-current{
    z-index: 1002;
  }
}

.tooltip-content {
  display: flex;
  flex-direction: column;
  /* max-height: 200px; */
  overflow-y: auto;
  padding: 0 4px;
}

.alarm-item {
  display: flex;
  padding: 3px 0;
  border-bottom: 1px solid var(--border-color);
}

.alarm-item:last-child {
  border-bottom: none;
}

.alarm-key {
  font-weight: 600;
  font-size: 13px;
  color: #333333;
  margin-right: 6px;
  flex-shrink: 0;
}

.alarm-value {
  font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
  font-size: 16px;
  color: #333333;
  word-break: break-all;
  font-weight: 800;
  .unit{
    font-size: 12px;
    font-weight: 400;
  }
  &.normal{
    color: #F68621;
  }

  &.warn{
    color: #DC362E;
  }
}

.realtime-item {
  display: flex;
  padding: 3px 0;
  font-size: 16px;
  // margin-top: 6px;
  font-weight: 800;
}

.realtime-label {
  font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
  font-weight: 600;
  font-size: 16px;
  color: #333333;
  margin-right: 6px;
  flex-shrink: 0;
}

.realtime-value {
  font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
  font-weight: 600;
  font-size: 16px;
  color: #333333;
  .unit{
    font-size: 12px;
    font-weight: 400;
  }
}

/* 过渡动画保持不变 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s;
}

.fade-enter,
.fade-leave-to {
  opacity: 0;
}
</style>