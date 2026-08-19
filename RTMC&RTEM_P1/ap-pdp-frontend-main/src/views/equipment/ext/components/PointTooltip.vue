<template>
  <transition name="fade">
    <div class="point-tooltip" v-if="isShow" :class="{ 'normal-current': isCurrent }" :style="{
      left: `${position.x}px`,
      top: `${position.y}px`,
      background: statusBackground,
      border: statusBorder,
      '--border-color': statusBorderColor
    }">
      <div class="tooltip-content">
        <!-- 告警数据 -->
        <template v-if="!point?.name?.includes('差值') || !point.level">
          <div v-for="(item, index) in point.alarmItems" :key="item.key" class="alarm-item">
            <span class="alarm-value" :class="{ 'normal': point.level == 1, 'warn': point.level == 2 }">{{ Number(item.value).toFixed(2) }} <span class="unit">{{ getUnit(item.key) }}</span> </span>
          </div>
         </template>
         <div class="alarm-item" v-else>
          <span class="alarm-value" :class="{ 'normal': point.level == 1, 'warn': point.level == 2 }">{{ Math.abs((Number(point.alarmItems[0].value) - Number(point.alarmItems[1].value))).toFixed(2) }} <span class="unit">{{ getUnit(point.alarmItems[0].key) }}</span> </span>
         </div>
        <div v-if="!isCurrent && point.alarmItems.length === 0" class="alarm-item">
          <span class="alarm-value">无报警数据</span>
        </div>

        <!-- 实时数据 -->
        <div v-for="(item, index) in point.latestData" :key="item.id" class="realtime-item">
          <span class="realtime-value">{{ Number(item.value).toFixed(2) }} <span class="unit">{{ getUnit(item.dataPointId) }}</span> </span>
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
        if(this.point.level || this.point.latestData){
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
    },
    parsedLatestData() {
      if (!this.point.latestData) return null;
      try {
        return JSON.parse(this.point.latestData);
      } catch (e) {
        console.error("解析latestData失败:", e);
        return null;
      }
    },
  },

  methods: {

    getUnit(id) {
      if (id === null || id === undefined) return ''
      const key = String(id).toUpperCase()

      const UNIT_MAP = [
        { re: /PRESSURE/, unit: 'Bar' },
        { re: /\bPH\b/, unit: 'pH' },
        { re: /(CURRENT|^-?I\d?|[\-]I\b)/, unit: 'A' }, // 电流
        { re: /(^|\-)(V|VA|VB|VC)\b|ELE[-_ ]?CAB/, unit: 'V' }, // 电压
        { re: /TEMP|TEMPERATURE/, unit: '℃' },
        { re: /CONVEYOR[_\-\s]?SPEED|CONVEYORSPEED/, unit: 'm/min' },
        { re: /OIL[_\-\s]?FLOWRATE|OILFLOW/, unit: 'm³/h' },
        { re: /\bKWH\b/, unit: 'kWh' },
        { re: /\bTONS?\b/, unit: '吨' },
        { re: /HUM|HUMIDITY/, unit: '%' },
      ]

      for (const item of UNIT_MAP) {
        if (item.re.test(key)) return item.unit
      }
      return ''
    }
  },
  
};
</script>

<style lang="scss" scoped>
.point-tooltip {
  position: absolute;
  /* min-width: 160px; */
  /* max-width: 300px; */
  width: 100px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  z-index: 1000;
  pointer-events: auto;
  padding: 2px;
  transform: translateX(-50%);
  &.normal-current{
    z-index: 9999;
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
  font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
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