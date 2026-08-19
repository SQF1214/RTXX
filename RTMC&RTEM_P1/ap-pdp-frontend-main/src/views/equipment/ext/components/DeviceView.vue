<template>
  <div class="dashboard">
    <!-- 设备图 -->
    <el-card class="map-card">
      <div
        ref="svgContainer"
        class="svg-container"
        @wheel="handleWheel"
        @mousedown="startPan"
        @mousemove="doPan"
        @mouseup="endPan"
        @mouseleave="panning && endPan()"
      >
        <!-- 新增重置按钮 -->
        <el-button
          class="reset-btn"
          type="primary"
          icon="el-icon-refresh"
          size="mini"
          @click="resetTransform"
          >重置视图</el-button
        >
       <div class="alert-switch">
        <span>声光报警</span>
         <el-switch
          style="display: block"
          v-model="alertSwitch.isAlert"
          @change="changeAlertSwitch"
          :active-value="1"
          :inactive-value="0"
          active-color="#13ce66"
          inactive-color="#999999">
        </el-switch>
       </div>
      
        <svg
          ref="svgElement"
          :viewBox="`0 0 ${bgImageSize.width} ${bgImageSize.height}`"
          preserveAspectRatio="xMidYMid meet"
        >
          <g id="transform-group" :transform="transformString">
            <image
              x="0"
              y="-10"
              :width="bgImageSize.width"
              :height="bgImageSize.height"
              :href="backgroundImage"
            />
            <g v-for="point in validPoints" :key="point.id">
              <image
                :data-status="point.status"
                :x="point.x - 8"
                :y="point.y - 18"
                width="6"
                height="6"
                :href="getStatusIcon(point.level, point.id)"
                class="device-point"
                @click="showPopover(point)"
                @mouseenter="showRealValuePopover(point)"
                @mouseleave="currentPop = ''"
              />
            </g>
          </g>
        </svg>
        <!-- 非正常状态的提示框 -->
        <PointTooltip
          v-for="point in activePoints"
          v-if="currentPop == point.id"
          :key="'tooltip-' + point.id"
          :point="point"
          :position="tooltipPositions[point.id]"
          :isCurrent="currentPop == point.id"
        />
      </div>
    </el-card>

    <!-- 弹出框 -->
    <el-popover
      v-for="point in validPoints"
      :key="`popover-${point.id}`"
      v-model="point.visible"
      :ref="`popover-${point.id}`"
      placement="right"
      trigger="manual"
      popper-class="custom-popover"
    >
      <div class="popover-content">
        <div
          v-if="point.level"
          class="detail-header"
          @click="toAlertDetail(point)"
        >
          <span class="detail-text">详情</span>
          <div class="detail-dots">
            <span class="dot"></span>
            <span class="dot"></span>
            <span class="dot"></span>
          </div>
        </div>
        <p v-if="point.level">
          <i>报警编号:</i> <span>{{ point.alarmLogId }}</span>
        </p>
        <p>
          <i>名称:</i> <span>{{ point.sensorName }}</span>
        </p>
        <p v-if="point.level">
          <i>报警名称:</i> <span>{{ point.name }}</span>
        </p>
        <p>
          <i>子部件名称:</i> <span>{{ point.subPartName }}</span>
        </p>
        <p v-if="point.level">
          <i>级别:</i>
          <span
            :style="{ color: point.level === '1' ? '#F68621' : '#DC362E' }"
            >{{ point.level === '1' ? '一般' : '严重' }}</span
          >
        </p>
        <p v-if="point.level">
          <i>状态:</i>
          <span :class="statusClass(point.status)">{{
            point.status == '1'
              ? '待确认'
              : point.status == '2'
              ? '处理中'
              : point.status == '3'
              ? '待关闭'
              : '已关闭'
          }}</span>
        </p>

        <template v-if="point.level && point.alarmItems?.length > 0">
          <p v-for="item in point.alarmItems">
            <i>{{ getName(item.key) + ' ' }} 触发值:</i>
            <span>{{ item.value }} {{ getUnit(point.id) }}</span>
          </p>
        </template>

        <template v-if="point.latestData?.length > 0">
          <p v-for="latest in point.latestData">
            <i>{{ getName(latest.dataPointId) + ' ' }} 实时值:</i>
            <span>{{ latest.value }} {{ getUnit(point.id) }}</span>
          </p>
        </template>
        <p v-if="point.level">
          <i>发生时间:</i> <span>{{ point.createTime || '' }}</span>
        </p>
      </div>
      <div
        :ref="`trigger-${point.id}`"
        slot="reference"
        class="invisible-trigger"
      ></div>
    </el-popover>

    <el-row class="bottom-row" :gutter="12">
      <el-col :span="12" class="card-col left">
        <el-card class="auto-height-card">
          <el-row :gutter="10" class="metrics-grid">
            <el-col v-for="(metric, index) in metrics" :key="index" :span="8">
              <div class="metric-item" :style="index === 0 ? statusStyle : {}">
                <div class="metric-title">{{ metric.title }}</div>
                <div
                  class="metric-value"
                  :style="index === 0 ? statusTextStyle : {}"
                >
                  {{ metric.value }}
                </div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>

      <!-- 报警事件卡片 -->
      <el-col :span="12" class="card-col right">
        <el-card class="auto-height-card">
          <div class="title-container">
            <div class="title">
              <img
                class="title-icon"
                src="../../../../assets/images/title-icon.png"
                alt=""
              />
              <div class="title-text">报警次数</div>
            </div>
            <div class="alert-tabs">
              <div
                class="alert-tab"
                :class="{ active: cycle === 'nowAlarm' }"
                @click="changeCycleType('nowAlarm')"
              >
                当前
              </div>
              <div
                class="alert-tab"
                :class="{ active: cycle === 'day' }"
                @click="changeCycleType('day')"
              >
                今日
              </div>
              <div
                class="alert-tab"
                :class="{ active: cycle === 'week' }"
                @click="changeCycleType('week')"
              >
                本周
              </div>
              <div
                class="alert-tab"
                :class="{ active: cycle === 'month' }"
                @click="changeCycleType('month')"
              >
                本月
              </div>
            </div>
          </div>

          <el-row :gutter="10">
            <!-- 第一行仪表盘 -->
            <el-col v-for="(box, idx) in boxes" :key="idx" :span="6">
              <div class="group-box" :class="{ active: box.isActive }">
                <div class="group-div" @click="filterSensor(box)">
                  <div class="group-div-top">
                    <span class="group-div-top-title">{{ box.title }}</span>
                    <img
                      class="card-propert"
                      :src="cardPropert1"
                      alt="icon"
                      @click.stop="toGrafana(box.url, box.favoriteNo)"
                    />
                  </div>
                  <div class="group-div-bottom">
                    <span class="group-div-bottom-num red">{{
                      box.serious
                    }}</span>
                    <span class="group-div-bottom-num yellow">{{
                      box.general
                    }}</span>
                  </div>
                </div>
              </div>
            </el-col>
          </el-row>
          <el-row :gutter="10">
            <!-- 第二行仪表盘 -->
            <el-col
              v-for="(cool, cidx) in cools"
              :key="'cool-' + cidx"
              :span="6"
            >
              <div class="group-box" :class="{ active: cool.isActive }">
                <div class="group-div" @click="filterSensor(cool)">
                  <div class="group-div-top">
                    <span class="group-div-top-title">{{ cool.title }}</span>
                    <img
                      class="card-propert"
                      :src="cardPropert1"
                      alt="icon"
                      @click.stop="toGrafana(cool.url, cool.favoriteNo)"
                    />
                  </div>
                  <div class="group-div-bottom">
                    <span class="group-div-bottom-num red">{{
                      cool.serious
                    }}</span>
                    <span class="group-div-bottom-num yellow">{{
                      cool.general
                    }}</span>
                  </div>
                </div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>
    <el-dialog
      :visible.sync="alertDialogVisible"
      width="500px"
      center
      :show-close="false"
      :close-on-click-modal="false"
      class="alert-dialog"
      :class="hasSeriousAlert?'serious-dialog':'normal-dialog'"
    >
      <div class="top">
        <img :src="hasSeriousAlert ? seriousAlert : normalAlert" alt="icon" />
      </div>
      <p>警报</p>
      <div class="alert-dialog-content">
        当前存在报警,请立即处理!!! 
      </div>
      <template v-for="(item, index) in alertNumList">
        <h5 class="alert-dialog-item" v-if="item.serious || item.normal" :key="index">{{ item.name }}: <span class="normal" v-if="item.normal">一般报警</span><span class="serious" v-if="item.serious">严重报警</span> </h5>
      </template>
      <span slot="footer" class="dialog-footer">
        <el-button type="primary" @click="alertDialogVisible = false"
          >确 定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { debounce } from 'lodash'
import { getToken } from '@/utils/auth'
import axios from 'axios'
import moment from 'moment'
import PointTooltip from './PointTooltip.vue'
import { getUserAlertPermission, updateUserAlertPermission, addUserAlertPermission } from '@/api/system'
import { mapGetters } from 'vuex'

import {
  getWorkStatus,
  listSensorAlarm,
  getAlertBySensorType,
} from '@/api/equipment'
const defaultNumList = [{
  id: 90,
  name: '冷却水系统',
  normal: 0,
  serious: 0
},{
  id: 93,
  name: '机头压力',
  normal: 0,
  serious: 0
},{
  id: 96,
  name: '机头电流',
  normal: 0,
  serious: 0
},{
  id: 97,
  name: '液压站',
  normal: 0,
  serious: 0
},{
  id: 95,
  name: '配电箱',
  normal: 0,
  serious: 0
},{
  id: 128,
  name: '传送带',
  normal: 0,
  serious: 0
},{
  id: 119,
  name: '变速箱油压',
  normal: 0,
  serious: 0
},
{
  id: 121,
  name: '变速箱油速',
  normal: 0,
  serious: 0
}]
export default {
  name: 'DeviceView',
  components: {
    PointTooltip,
  },
  data() {
    return {
      alertSwitch: {
        isAlert: false,
        userId: this.$store.state.user.userId
      },
      baseUrl: process.env.VUE_APP_BASE_API,
      alertDialogBgColor: 'red',
      normalAlert: require('@/assets/imgs/normalAlert.png'),
      seriousAlert: require('@/assets/imgs/seriousAlert.png'),
      hasSeriousAlert: false,
      alertDialogVisible: false,
      alertNumList: JSON.parse(JSON.stringify(defaultNumList)),
      currentPop: null,
      rtmc: false,
      timer: null,
      bgImageSize: { width: 400, height: 300 },
      alertRecords: [],
      allPoint: [],
      points: [],
      currentBox: null,
      cycle: 'nowAlarm',
      audio: new Audio(require('@/assets/audio/alert.wav')),
      pointIcon: require('@/assets/images/point-icon.png'),
      transform: { x: 0, y: -100, scale: 1 },
      backgroundImage: require('@/assets/svgs/device-svg.svg'),
      panning: false,
      startPanX: 0,
      startPanY: 0,
      lastWheelTime: 0,
      windowWidth: window.innerWidth,
      resizeObserver: null,
      tooltipPositions: {},
      activePoints: [],
      workStatus: '未知',
      productCode: '-',
      productionSpeed: '0.00',
      runtimeHours: '0.0',
      downtimeMinutes: '0.0',
      smallStops: '0',
      pressureData: { general: 0, serious: 0 },
      phData: { general: 0, serious: 0 },
      currentData: { general: 0, serious: 0 },
      tempData: { general: 0, serious: 0 },
      voltData: { general: 0, serious: 0 },
      alarmData: [],
      metrics: [
        { title: '运行状态', value: '未知' },
        { title: '产品号码', value: '-' },
        { title: '生产速度(米/分钟)', value: '0.00' },
        { title: '当日运行时间(小时)', value: '0.0' },
        { title: '当日停机时间(分钟)', value: '0.0' },
        { title: '当日小停机次数', value: '0' },
      ],
      // 第一行仪表盘
      boxes: [
        { title: '机头压力', general: 0, serious: 0, isActive: false },
        { title: '变速箱油压', general: 0, serious: 0, isActive: false },
        { title: '变速箱油速', general: 0, serious: 0, isActive: false },
        { title: '电机电流', general: 0, serious: 0, isActive: false },
      ],
      // 第二行仪表盘
      cools: [
        { title: '传送带', general: 0, serious: 0, isActive: false },
        { title: 'PH值', general: 0, serious: 0, isActive: false },
        { title: '液压站温度', general: 0, serious: 0, isActive: false },
        { title: '配电箱电压', general: 0, serious: 0, isActive: false },
      ],
      cardPropert: require('@/assets/images/card-propert.png'),
      cardPropert1: require('@/assets/images/card-propert1.png')
    }
  },
  computed: {
    ...mapGetters(['lan', 'roleList']),
    transformString() {
      return `translate(${this.transform.x}, ${this.transform.y}) scale(${
        this.transform.scale
      })`
    },
    statusStyle() {
      return {
        background:
          this.workStatus === '运行中'
            ? 'rgba(141,198,63,0.08)'
            : 'rgba(220,54,46,0.08)',
      }
    },
    statusTextStyle() {
      return {
        color: this.workStatus === '运行中' ? '#8DC63F' : '#DC362E',
      }
    },
    // 只包含有效坐标的点
    validPoints() {
      return this.points.filter((point) => !isNaN(point.x) && !isNaN(point.y))
    },
  },
  mounted() {
    this.getMetrics()
    this.getListSensorAlarm()
    this.getAlertsBySensorType()
    this.transformGroup = this.$refs.svgElement.querySelector(
      '#transform-group'
    )

    this.resizeObserver = new ResizeObserver(
      debounce(() => {
        this.handleWindowResize()
      }, 300)
    )

    this.resizeObserver.observe(this.$el)
    this.handleWindowResize()

    this.timer = setInterval(() => {
      this.getMetrics()
      this.getListSensorAlarm()
      this.getAlertsBySensorType()
    }, 60000) // 每60秒刷新一次

    // 添加全局点击事件监听
    document.addEventListener('click', this.handleGlobalClick)
  },
  beforeDestroy() {
    if (this.resizeObserver) {
      this.resizeObserver.disconnect()
    }
    if (this.timer) {
      clearInterval(this.timer)
    }
    // 移除全局点击事件监听
    document.removeEventListener('click', this.handleGlobalClick)
  },
  methods: {

    // 报警提示开关
    changeAlertSwitch(){
      if(this.alertSwitch.id){
        updateUserAlertPermission(this.alertSwitch).then(async (res) => {
          const { data } = await getUserAlertPermission(this.$store.state.user.userId)
          if(data?.userId){
            this.alertSwitch = data
          }
          this.$message.success('操作成功')
        })
      }else{
        addUserAlertPermission(this.alertSwitch).then(async (res) => {
          const { data } = await getUserAlertPermission(this.$store.state.user.userId)
          if(data?.userId){
            this.alertSwitch = data
          }
          this.$message.success('操作成功')
        })
      }
    },

    resetTransform() {
      this.transform = { x: 0, y: -100, scale: 1 }
      this.updateTransform()
      this.updateAllTooltipPositions()
      this.updateAllPopovers()
      this.validPoints.forEach((point) => {
        point.visible = false
      })
    },

    getUnit(id) {
      if (id.includes('Pressure')) {
        return 'Bar'
      }
      if (id.includes('PH')) {
        return 'pH'
      }
      if (id.includes('Current')) {
        return 'A'
      }
      if (id.includes('-V') || id.includes('ELE-CAB')) {
        return 'V'
      }
      if (id.includes('Temp')) {
        return '℃'
      }
      if (id.includes('ConveyorSpeed-')){
         return 'm/min'
      }
      if(id.includes('Oil-Flowrate')){
        return 'm³/h'
      }
    },

    getName(id) {
      if(id.includes('-PLC')){
        return '传送带速度-PLC'
      }
      if(id.includes('-Oil-Pressure')){
        return '齿轮箱油压'
      }
      if(id.includes('-Oil-Flowrate')){
        return '齿轮箱流速'
      }
      if (id.includes('Pressure')) {
        return '机头压力'
      }
      if (id.includes('PH-1')) {
        return 'PH1'
      }
      if (id.includes('PH-2')) {
        return 'PH2'
      }
      if (id.includes('Current')) {
        return '机头电流'
      }
      if (id.includes('-VA')) {
        return 'A相电压'
      }
      if (id.includes('-VB')) {
        return 'B相电压'
      }
      if (id.includes('-VC')) {
        return 'C相电压'
      }
      if (id.includes('Temp')) {
        return '温度'
      }
      if (id.includes('ConveyorSpeed-')){
         return '传送带速度'
      }
    },

    parsedLatestData(latestData) {
      if (!latestData) return '-'
      try {
        return Number(JSON.parse(latestData).value).toFixed(2) || ''
      } catch (e) {
        console.error('解析latestData失败:', e)
        return ''
      }
    },

    statusClass(status) {
      return {
        pending: status == 1,
        confirmed: status == 2,
        'to-close': status == 3,
        closed: status == 4,
      }
    },

    toAlertDetail(row) {
      const obj = JSON.stringify({
        alarmLogId: row.alarmLogId,
      })
      window.open(
        `${window.location.origin}/#/alert/currentAlertDetail?data=${obj}`,
        '_blank'
      )
    },

    toGrafana(url, favoriteNo) {
      const baseUrl = window.location.href.split('#')[0]
      if (url && (url[this.lan] || url['zh'])) {
        localStorage.setItem('urls', JSON.stringify(url))
        window.open(
          `${
            window.location.origin
          }/#/analyse/RTMC/detail?baseUrl=${baseUrl}&favoriteNo=${favoriteNo}&method=memery`,
          '_blank'
        )
      }
    },

    changeCycleType(cycle) {
      this.cycle = cycle
      this.points = this.allPoint
      this.getAlertsBySensorType()
    },

    getAlertsBySensorType() {
      getAlertBySensorType({
        cycle: this.cycle,
      }).then((res) => {
        this.alertRecords = res.data
        this.processAlarmData()
      })
    },

    // 筛选传感器
    filterSensor(box) {
      this.$nextTick(() => {
        // 重置所有仪表盘的激活状态
        this.boxes.forEach((b) => (b.isActive = false))
        this.cools.forEach((c) => (c.isActive = false))
        if (this.currentBox !== box) {
          this.currentBox = box
          this.$set(box, 'isActive', !box.isActive)
          this.points = this.allPoint.filter(
            (point) => point.sensorType === box.sensorType
          )
        } else {
          this.points = this.allPoint
          this.currentBox = null
        }

        // 缩放后立即更新所有提示框位置
        this.updateAllTooltipPositions()
      })
      this.$forceUpdate()
    },

    // 解析位置字符串
    parsePosition(positionStr) {
      if (!positionStr) return [NaN, NaN]

      // 提取坐标值
      const matches = positionStr.match(/x:\s*(\d+)\s*,\s*y:\s*(\d+)/i)
      if (matches && matches.length >= 3) {
        return [parseFloat(matches[1]), parseFloat(matches[2])]
      }
      return [NaN, NaN]
    },

    updateAlertNum(id, type){
      this.alertNumList.forEach(item => {
        if(id == item.id){
          item[type] +=1
        }
      })
    },

    // 解析告警数据
    parseAlarmData(alarmData) {
      this.hasSeriousAlert = false
      this.alertDialogVisible = false
      const points = []
      const positionMap = new Map()
      this.alertNumList = JSON.parse(JSON.stringify(defaultNumList))

      const rtmcEnum = ['90', '93', '96', '97', '95', '128', '119', '121']

      alarmData.forEach((item) => {
        const sensorType = Object.keys(item)[0]
        const sensors = item[sensorType]

        if(rtmcEnum.includes(sensorType)){
          sensors.forEach((sensor) => {
            // 解析位置
            const [originalX, originalY] = this.parsePosition(sensor.position)
            if (isNaN(originalX) || isNaN(originalY)) return

            // 处理坐标重叠
            const coordKey = `${originalX},${originalY}`
            let offsetCount = positionMap.get(coordKey) || 0

            // 创建新变量存储最终坐标
            let finalX = originalX
            let finalY = originalY

            if (offsetCount > 0) {
              // 偏移坐标避免重叠 - 使用新变量
              finalX = originalX + offsetCount * 5
              finalY = originalY + offsetCount * 5
            }
            positionMap.set(coordKey, offsetCount + 1)

            // 状态转换
            // let status = 0;
            // if (['1', '2', '3'].includes(sensor.status)) {
            //   status = sensor.level === '2' ? 2 : 1;
            // }

            // 格式化告警数据
            let alarmItems = []

            try {
              // 解析JSON格式的告警数据
              if (sensor.alarmData && sensor.alarmData.startsWith('{')) {
                if(this.alertSwitch.isAlert){
                  if(sensor.status == 1){
                    this.audio.play()
                    if (sensor.level == 2) {
                      this.hasSeriousAlert = true
                      this.updateAlertNum(sensorType, 'serious')
                    }else{
                      this.updateAlertNum(sensorType, 'normal')
                    }
                    this.alertDialogVisible = true
                  }
                }
                
                
                const data = JSON.parse(sensor.alarmData || '{}')
                alarmItems = Object.entries(data).map(([key, value]) => ({
                  key,
                  value,
                }))
              } else if (sensor.alarmData) {
                alarmItems = [{ key: '报警', value: sensor.alarmData }]
              }
            } catch (e) {
              alarmItems = [{ key: '数据', value: '解析失败' }]
            }

            points.push({
              id: sensor.sensorId,
              alarmLogId: sensor.alarmLogId,
              name: sensor.name,
              sensorName: sensor.sensorName,
              x: finalX,
              y: finalY,
              status: sensor.status,
              remark: sensor.alarmData,
              sensorType: sensor.sensorType,
              position: sensor.position,
              alarmData: sensor.alarmData,
              level: sensor.level,
              latestData: sensor.latestData
                ? JSON.parse(sensor.latestData)
                : null,
              alarmItems,
              visible: false,
              subPartName: sensor.subPartName,
              createTime: sensor.createTime
                ? moment(sensor.createTime).format('YYYY-MM-DD HH:mm:ss')
                : null,
            })
          })
        }
      })
      return points
    },

    // 处理告警数据
    processAlarmData() {
      // 机头压力
      this.pressureData = this.alertRecords.filter(
        (item) => item.typeName === 'Extruder Head Pressure'
      )[0] || { general: 0, serious: 0 }
      // PH值
      this.phData = this.alertRecords.filter(
        (item) => item.typeName === 'Extruder Cooling Water PH'
      )[0] || { general: 0, serious: 0 }
      // 电机电流
      this.currentData = this.alertRecords.filter(
        (item) => item.typeName === 'Extruder Head Current'
      )[0] || { general: 0, serious: 0 }
      // 液压站温度
      this.tempData = this.alertRecords.filter(
        (item) => item.typeName === 'Extruder Hydraulic Station Temp'
      )[0] || { general: 0, serious: 0 }
      // 配电箱电压
      this.voltData = this.alertRecords.filter(
        (item) => item.typeName === 'Extruder Cabinet Voltage'
      )[0] || { general: 0, serious: 0 }
      // 变速箱油压
      this.gearBoxOilPrseData = this.alertRecords.filter(
        (item) => item.typeName === 'Extruder Head Oil-Pressure'
      )[0] || { general: 0, serious: 0 }
      // 变速箱油速
      this.gearBoxOilFrData = this.alertRecords.filter(
        (item) => item.typeName === 'Extruder Head Oil-Flowrate'
      )[0] || { general: 0, serious: 0 }
      // 传送带
      this.conveyorData = this.alertRecords.filter(
        (item) => item.typeName === 'Extruder Conveyor Speed'
      )[0] || { general: 0, serious: 0 }

      // 更新布局数据
      this.metrics[0].value = this.workStatus
      this.metrics[1].value = this.productCode
      this.metrics[2].value = this.productionSpeed
      this.metrics[3].value = this.runtimeHours
      this.metrics[4].value = this.downtimeMinutes
      this.metrics[5].value = this.smallStops

      // 更新仪表盘数据（移除总数显示）
      this.boxes[0] = {
        ...this.pressureData,
        title: '机头压力',
        isActive: false,
        url: {
          zh:
            'grafana/d/b6469de1-18a0-4ad3-a359-786ef1ed18c5/e69cba-e5a4b4-e58e8b-e58a9b?orgId=1&timezone=browser&theme=light&kiosk',
          en:
            'grafana/d/b6469de1-18a0-4ad3-a359-786ef1ed18c5EN/e69cba-e5a4b4-e58e8b-e58a9b-en?orgId=1&timezone=browser&theme=light&kiosk',
        },
        favoriteNo: '2',
      }
      this.boxes[1] = {
        ...this.gearBoxOilPrseData,
        title: '变速箱油压',
        isActive: false,
        url: {
          'zh': 'grafana/d/b8496764-7ab6-436e-8542-9b25ec192025/936e4f3?orgId=1&timezone=browser&theme=light&kiosk=true',
          'en': 'grafana/d/B8496764-7ab6-436e-8542-9b25ec192025en/fafbc96?orgId=1&timezone=browser&theme=light&kiosk=true' 
        },
        favoriteNo: '15',
      }
      this.boxes[2] = {
        ...this.gearBoxOilFrData,
        title: '变速箱油速',
        isActive: false,
        url: {
          'zh': 'grafana/d/056a06ac-113a-449b-a676-401869766051/beb9cfc?orgId=1&timezone=browser&theme=light&kiosk=true',
          'en': 'grafana/d/056a06ac-113a-449b-a676-401869766051en/839e3ee?orgId=1&timezone=browser&theme=light&kiosk=true' 
        },
        favoriteNo: '16',
      }
      this.boxes[3] = {
        ...this.currentData,
        title: '电机电流',
        isActive: false,
        url: {
          'zh': 'grafana/d/44ec35a0-a716-42d4-94f4-5926f9c5dd58/e69cba-e5a4b4-e794b5-e6b581?orgId=1&timezone=browser&theme=light&kiosk=true',
          'en': 'grafana/d/44ec35a0-a716-42d4-94f4-5926f9c5dd58EN/e69cba-e5a4b4-e794b5-e6b581-en?orgId=1&timezone=browser&theme=light&kiosk=true',
        },
        favoriteNo: '9',
      }

      this.cools[0] = {
        ...this.conveyorData,
        title: '传送带',
        isActive: false,
        url: {
          'zh': 'grafana/d/7e4921c9-0a00-4373-8621-c7c02160f530/3194532?orgId=1&timezone=browser&theme=light&kiosk=true',
          'en': 'grafana/d/7e4921c9-0a00-4373-8621-c7c02160f530en/e8e6272?orgId=1&timezone=browser&theme=light&kiosk=true' 
        },
        favoriteNo: '14',
      }
      this.cools[1] = {
        ...this.phData,
        title: 'PH值',
        isActive: false,
        url: {
          'zh': 'grafana/d/f6a66e6d-765a-498e-b9db-d1695ca43c0a/e68ca4-e587ba-e69cba-phe580bc?orgId=1&timezone=browser&theme=light&kiosk=true',
          'en': 'grafana/d/f6a66e6d-765a-498e-b9db-d1695ca43c0aEN/e68ca4-e587ba-e69cba-phe580bc-en?orgId=1&timezone=browser&theme=light&kiosk=true',
        },
        favoriteNo: '1',
      }
      this.cools[2] = {
        ...this.tempData,
        title: '液压站温度',
        isActive: false,
        url: {
          zh:
            'grafana/d/5a5d93f1-09d3-4645-b3a3-ed20decea891/e6b6b2-e58e8b-e7ab99?orgId=1&timezone=browser&theme=light&kiosk=true',
          en:
            'grafana/d/5a5d93f1-09d3-4645-b3a3-ed20decea891en/e6b6b2-e58e8b-e7ab99-en?orgId=1&timezone=browser&theme=light&kiosk=true',
        },
        favoriteNo: '11',
      }
      this.cools[3] = {
        ...this.voltData,
        title: '配电箱电压',
        isActive: false,
        url: {
          zh:
            'grafana/d/ea05df88-bce3-46b1-8418-4375d7ac257e/e9858d-e794b5-e7aeb1?orgId=1&timezone=browser&theme=light&kiosk=true',
          en:
            'grafana/d/ea05df88-bce3-46b1-8418-4375d7ac257een/e9858d-e794b5-e7aeb1-en?orgId=1&timezone=browser&theme=light&kiosk=true',
        },
        favoriteNo: '12',
      }
      this.$forceUpdate()
    },

    // 获取传感器告警列表
    async getListSensorAlarm() {

      const { data } = await getUserAlertPermission(this.$store.state.user.userId)
      if(data?.userId){
        this.alertSwitch = data
      }

      const response = await axios.get(
        this.baseUrl + '/alarm/alarm/alarmAudio/viewFile?v=' + new Date().getTime(),
        {
          headers: {
            Authorization: `Bearer ${getToken()}`, // 携带 Token
          },
          responseType: 'blob', // 接收二进制数据
        }
      )
      // 无文件时会返回错误信息，错误信息回事json格式，故判断数据类型json
      if(!response.data.type.includes('json')){
        const blob = new Blob([response.data])
        this.audio = new Audio(URL.createObjectURL(blob))
      }

      listSensorAlarm()
        .then((res) => {
          if (res.code === '0000') {
            this.alarmData = res.data
            this.allPoint = this.parseAlarmData(res.data)
            this.points = [...this.allPoint]
            // 初始化所有点位的提示框
            this.updateAllTooltipPositions()
          } else {
            console.error('获取报警数据失败:', res.msg)
          }
        })
        .catch((error) => {
          console.error('报警数据请求错误:', error)
        })
    },

    // 获取工作状态指标
    getMetrics() {
      getWorkStatus()
        .then((res) => {
          if (res.code === '0000') {
            const data = res.data
            this.workStatus = data.Line_in_prod === 1 ? '运行中' : '停止'
            this.productCode = data.pcode || '-'
            this.productionSpeed =
              data.Line_in_prod === 1 ? data.prod_speed_takeaway.toFixed(2) : 0
            this.runtimeHours = (data.runTime / 3600).toFixed(1)
            this.downtimeMinutes = (data.downTime / 60).toFixed(1)
            this.smallStops = data.smallDownCount

            // 更新指标数据
            this.metrics[0].value = this.workStatus
            this.metrics[1].value = this.productCode
            this.metrics[2].value = this.productionSpeed
            this.metrics[3].value = this.runtimeHours
            this.metrics[4].value = this.downtimeMinutes
            this.metrics[5].value = this.smallStops
          } else {
            console.error('获取工作状态失败:', res.msg)
          }
        })
        .catch((error) => {
          console.error('API请求错误:', error)
        })
    },

    // 更新SVG变换
    updateTransform() {
      this.transformGroup.setAttribute('transform', this.transformString)
    },

    // 缩放
    handleWheel(e) {
      e.preventDefault()
      const now = Date.now()
      if (now - this.lastWheelTime < 50) return
      this.lastWheelTime = now

      const container = this.$refs.svgContainer
      const rect = container.getBoundingClientRect()
      const mouseX = e.clientX - rect.left
      const mouseY = e.clientY - rect.top

      const zoomIntensity = 0.3
      const wheel = -e.deltaY * 0.001
      const zoomFactor = Math.exp(wheel * zoomIntensity)
      const newScale = this.transform.scale * zoomFactor

      const minScale = 0.3
      const maxScale = 10
      if (newScale < minScale || newScale > maxScale) return

      const worldX = (mouseX - this.transform.x) / this.transform.scale
      const worldY = (mouseY - this.transform.y) / this.transform.scale

      this.transform.x -= worldX * (newScale - this.transform.scale)
      this.transform.y -= worldY * (newScale - this.transform.scale)
      this.transform.scale = newScale
      this.updateTransform()

      // 缩放后立即更新所有提示框位置
      this.updateAllTooltipPositions()

      // 更新所有弹出框位置
      this.updateAllPopovers()
      this.validPoints.forEach((point) => {
        point.visible = false // 缩放后关闭所有弹窗
      })
    },

    // 开始平移
    startPan(e) {
      if (e.button === 0) {
        e.preventDefault()
        this.panning = true
        this.startPanX = e.clientX
        this.startPanY = e.clientY
        this.$refs.svgContainer.style.cursor = 'grabbing'
      }
    },

    // 执行平移
    doPan(e) {
      if (!this.panning) return
      e.preventDefault()

      const dx = (e.clientX - this.startPanX) / this.transform.scale
      const dy = (e.clientY - this.startPanY) / this.transform.scale

      this.transform.x += dx
      this.transform.y += dy
      this.startPanX = e.clientX
      this.startPanY = e.clientY
      this.updateTransform()

      // 平移后立即更新所有提示框位置
      this.updateAllTooltipPositions()

      // 更新所有弹出框位置
      this.updateAllPopovers()
      this.validPoints.forEach((point) => {
        point.visible = false // 平移后关闭所有弹窗
      })
    },

    // 结束平移
    endPan() {
      this.panning = false
      this.$refs.svgContainer.style.cursor = 'grab'
    },

    // 获取状态图标
    getStatusIcon(level, id) {
      let file = 'ph'
      if (id.includes('Pressure')) {
        file = 'pressure'
      } else if (id.includes('Temp')) {
        file = 'temperature'
      } else if (id.includes('Current')) {
        file = 'current'
      } else if (id.includes('ELE-CAB')) {
        file = 'voltage'
      } else if (id.includes('ConveyorSpeed')){
        file = 'ca'
      }
      const icons = [
        require(`@/assets/images/${file}/normal.png`), // 正常
        require(`@/assets/images/${file}/general.png`), // 一般
        require(`@/assets/images/${file}/serious.png`), // 严重
      ]
      return icons[level] || icons[0]
    },

    // 计算提示框位置
    calculateTooltipPosition(point) {
      // 仅处理非正常状态的点位
      if (point.status === 0) return

      const container = this.$refs.svgContainer
      const containerRect = container.getBoundingClientRect()
      const transformGroup = this.$refs.svgElement.querySelector(
        '#transform-group'
      )

      // 获取当前变换矩阵（包含平移+缩放）
      const matrix = transformGroup.getScreenCTM()

      // 创建SVG点并应用矩阵变换
      const svgPoint = this.$refs.svgElement.createSVGPoint()
      svgPoint.x = point.x
      svgPoint.y = point.y
      const screenPoint = svgPoint.matrixTransform(matrix)

      // 计算Tooltip位置
      const scrollX = window.scrollX || document.documentElement.scrollLeft
      const scrollY = window.scrollY || document.documentElement.scrollTop
      this.$set(this.tooltipPositions, point.id, {
        x: screenPoint.x - containerRect.left + scrollX + 10,
        y:
          screenPoint.y -
          containerRect.top +
          scrollY -
          40 +
          (1680 - window.innerWidth) * 0.017,
        // y: screenPoint.y - containerRect.top + scrollY - 30
      })

      // 确保点位在活动列表中
      if (!this.activePoints.some((p) => p.id === point.id)) {
        this.activePoints.push(point)
      }
    },

    // 更新所有提示框位置
    updateAllTooltipPositions() {
      this.activePoints = []
      this.validPoints.forEach((point) => {
        this.calculateTooltipPosition(point)
      })
    },

    // 窗口大小变化
    handleWindowResize: debounce(function() {
      this.windowWidth = window.innerWidth
      // 窗口大小变化后更新所有提示框位置
      this.updateAllTooltipPositions()
      // 更新所有弹出框位置
      this.updateAllPopovers()
    }, 300),

    // 显示实时值弹窗
    showRealValuePopover(point) {
      this.currentPop = point.id
    },
    // 显示报警弹窗
    showPopover(point) {
      // 关闭其他所有弹窗
      this.validPoints.forEach((p) => {
        if (p.id !== point.id) p.visible = false
      })

      // 切换弹窗状态
      point.visible = !point.visible

      // 更新弹窗位置
      if (point.visible) {
        this.$nextTick(() => {
          this.updatePopoverPosition(point)
        })
      }
    },

    // 动态计算弹窗位置
    updatePopoverPosition(point) {
      const container = this.$refs.svgContainer
      const triggerRef = this.$refs[`trigger-${point.id}`]?.[0]
      if (!triggerRef) return

      const transformGroup = this.$refs.svgElement.querySelector(
        '#transform-group'
      )
      const containerRect = container.getBoundingClientRect() // 获取容器位置
      const scrollX = window.scrollX || document.documentElement.scrollLeft
      const scrollY = window.scrollY || document.documentElement.scrollTop

      // 计算坐标（修正容器偏移和滚动条）
      const matrix = transformGroup.getScreenCTM()
      const svgPoint = this.$refs.svgElement.createSVGPoint()
      svgPoint.x = point.x
      svgPoint.y = point.y
      const screenPoint = svgPoint.matrixTransform(matrix)

      // 应用修正后的位置
      triggerRef.style.position = 'absolute'
      triggerRef.style.left = `${screenPoint.x -
        containerRect.left +
        scrollX +
        25}px`
      triggerRef.style.top = `${screenPoint.y -
        containerRect.top +
        scrollY +
        130}px`
    },

    // 更新所有弹出框位置
    updateAllPopovers() {
      this.validPoints.forEach((point) => {
        if (point.visible) {
          this.updatePopoverPosition(point)
        }
      })
    },

    // 点击事件
    handleGlobalClick(e) {
      // 点击是否在弹出框内
      const isInsidePopover = this.validPoints.some((point) => {
        const popoverRef = this.$refs[`popover-${point.id}`]
        return popoverRef?.popperElm?.contains(e.target)
      })

      // 点击是否在设备点上
      const isDevicePoint = e.target?.classList?.contains('device-point')

      // 如果不在任何弹出框内且不是设备点，关闭所有弹出框
      if (!isInsidePopover && !isDevicePoint) {
        this.validPoints.forEach((point) => {
          point.visible = false
        })
      }
    },
  },
}
</script>

<style lang="scss" scoped>
/deep/ .el-dialog {
  .el-dialog__title {
    color: #ffffff;
  }
  p{
    text-align: center;
    font-size: 20px;
    font-family: "Barlow-Bold", Arial, Helvetica, sans-serif;
    margin: 0px;
  }
}
 /deep/ .normal-dialog{
  .el-dialog {
    background: linear-gradient(to bottom, #FFBD81, #FFEEDF);
  }
  p{
    color: #DC362E;
  }
}

 /deep/ .serious-dialog{
  .el-dialog {
    background: linear-gradient(to bottom, #FFA5A0,#FFE8E6);
  }
  p{
    color: #DC362E;
  }
}

/deep/ .el-dialog__body{
  padding: 0px 20px 30px !important;
  overflow: hidden;
}


.dashboard {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.bottom-row {
  display: flex;
  flex-wrap: wrap;
}

.card-col {
  flex: 1;
  min-width: 300px;
  &.left {
    /deep/ .el-card__body {
      padding: 10px 20px !important;
    }
  }
  &.right {
    /deep/ .el-card__body {
      padding: 0px 20px 6px !important;
    }
  }
}

.auto-height-card {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}

.auto-height-card .el-card__body {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 15px 20px !important;
}

.map-card {
  flex: 0 0 auto;
  height: 40vh;
  min-height: 280px;
  max-height: 50%;
  margin-bottom: 16px;
  position: relative;
  .reset-btn {
    position: absolute;
    top: 0px;
    left: 10px;
    z-index: 10;
    font-size: 12px;
    padding: 2px 4px;
  }
  .alert-switch{
    display: flex;
    position: absolute;
    top: 0px;
    right: 10px;
    z-index: 10;
    font-size: 12px;
    padding: 2px 4px;
    span{
      line-height: 23px;
      display: block;
      margin-right: 5px;
    }
  }
  .autoRefresh {
    position: absolute;
    right: 0px;
    top: 0px;
    display: flex;
    align-items: center;
    .label {
      margin: 0 10px;
    }
  }
}

/* 指标网格样式 */
.metrics-grid {
  margin-bottom: 6px;
}

.metric-item {
  height: calc(15vh + 8px);
  border-radius: 8px;
  background: rgba(0, 78, 168, 0.03);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  display: flex;
  flex-direction: column;
  justify-content: center;
  margin-top: 10px;
}

.metric-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.1);
}

.metric-title {
  font-weight: 500;
  font-size: 16px;
  color: rgba(0, 0, 0, 0.5);
  text-align: center;
  font-style: normal;
  text-transform: none;
  margin-bottom: 10px;
}

.metric-value {
  font-weight: bold;
  font-size: 40px;
  color: #333333;
  text-align: center;
  font-style: normal;
  text-transform: none;
}

.group-box {
  background: rgba(0, 78, 168, 0.03);
  min-width: 0;
  overflow: hidden;
  border-radius: 8px;
  margin-bottom: 10px;
  height: calc(15vh - 10px);
}

.group-div {
  padding: 1rem;
  cursor: pointer;
}

.group-div-top {
  display: flex;
  flex-direction: row;
  align-items: center;
  margin-bottom: 10px;
  justify-content: space-between;
  gap: 5px;
  height: 30px;
}

.group-div-bottom {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 18px;
  justify-content: space-around;
}

.group-div-top-title {
  font-weight: 500;
  font-size: 14px;
  color: #666666;
  text-align: left;
  width: 80px;
  word-wrap: break-word;
}

.card-propert {
  width: 24px;
  height: 24px;
}

.group-div-bottom-num {
  font-weight: bold;
  font-size: 40px;
  color: #dc362e;
  text-align: left;
  font-style: normal;
  text-transform: none;
}

.group-div-bottom-num.red {
  color: #dc362e;
}

.group-div-bottom-num.yellow {
  color: #f59f00;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .bottom-row .el-col {
    width: 100% !important;
  }
}

@media (max-width: 768px) {
  .metrics-grid .el-col {
    width: 50% !important;
  }
}

.el-card {
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  border: none;
  width: 100%;
}

.el-card__header {
  padding: 15px 20px;
  border-bottom: none;
  font-weight: bold;
  color: #303133;
  background-color: #f8f9fa;
  font-size: 16px;
}

.title-container {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  .title {
    display: flex;
    gap: 8px;
  }
}

.title-icon {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}

.title-text {
  font-weight: 600;
  font-size: 16px;
  color: #333333;
  text-align: left;
  font-style: normal;
  text-transform: none;
}

.map-card .el-card__body {
  padding: 0 !important;
  height: calc(100% - 57px);
}

.svg-container {
  width: 100%;
  height: 100%;
  overflow: hidden;
  /* background-color: #f8f9fa; */
  position: relative;
  /* border: 1px solid #ebeef5; */
  border-radius: 4px;
}

svg {
  width: 100%;
  height: 100%;
  /* background-color: #f8f9fa; */
}

.device-point {
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
}

.device-point::after {
  content: '';
  position: absolute;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  top: -3px;
  left: -3px;
  z-index: -1;
  animation: pulse 2s infinite;
}

.device-point[data-status='1']::after {
  background: rgba(245, 159, 0, 0.2);
  box-shadow: 0 0 8px #f59f00;
}

.device-point[data-status='2']::after {
  background: rgba(220, 54, 46, 0.2);
  box-shadow: 0 0 8px #dc362e;
}

@keyframes pulse {
  0% {
    transform: scale(0.95);
    opacity: 0.7;
  }

  70% {
    transform: scale(1.1);
    opacity: 0.4;
  }

  100% {
    transform: scale(0.95);
    opacity: 0.7;
  }
}

.alert-card .el-card__body {
  padding: 15px;
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}

.alert-tabs {
  display: flex;
  justify-content: space-between;
  border: 1px solid #d9d9d9;
  margin: 11px 0;
  border-radius: 8px;
}

.alert-tab {
  padding: 8px 15px;
  cursor: pointer;
  font-weight: 400;
  font-size: 16px;
  color: #999999;
  line-height: 16px;
  font-style: normal;
  text-transform: none;
  position: relative;
  flex: 1 1 0%;
  text-align: center;
  min-width: 60px;
}

.alert-tab:not(:last-child)::after {
  content: '';
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 1px;
  height: 32px;
  background-color: #d9d9d9;
}

.alert-tab.active {
  background: #edf4ff;
  font-size: 16px;
  font-weight: 600;
  color: #004ea8;
}

.invisible-trigger {
  width: 0;
  height: 0;
  opacity: 0;
  position: absolute;
  pointer-events: none;
}

.popover-content p {
  display: flex;
  font-size: 12px;
  line-height: 2;
  margin: 0;
  color: #555555;
  font-family: 'Barlow-Regular', Arial, Helvetica, sans-serif;
}

.popover-content p i {
  display: block;
  font-style: normal;
  padding-right: 10px;
}

.popover-content p span {
  color: #333333;
  font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
  position: relative;
  &::before {
    position: absolute;
    content: ' ';
    left: 0px;
    top: 8px;
    border-radius: 50%;
    margin-right: 10px;
    opacity: 0.5;
  }
  &.pending {
    padding-left: 12px;
    color: #fedb00;
    &::before {
      width: 8px;
      height: 8px;
      background: #fedb00;
    }
  }
  &.confirmed {
    color: #004ea8;
    padding-left: 12px;
    &::before {
      width: 8px;
      height: 8px;
      background: #004ea8;
    }
  }
  &.to-close {
    padding-left: 12px;
    color: #8dc63f;
    &::before {
      width: 8px;
      height: 8px;
      background: #8dc63f;
    }
  }
}

.popover-content p:first-child {
  margin-top: 0;
}

.popover-content p:last-child {
  margin-bottom: 0;
}

* {
  box-sizing: border-box;
}

/* 新增激活状态样式 */
.group-box.active {
  background: rgba(0, 78, 168, 0.15) !important;
}
</style>

<style>
/* 在全局样式中添加 */
.custom-popover {
  position: relative;
  /* min-width: 320px; */
  padding: 10px 15px;
  color: #333333;
  border-radius: 6px;
  z-index: 99999 !important;
}

.detail-header {
  position: absolute;
  top: 13px;
  right: 15px;
  display: flex;
  align-items: center;
  cursor: pointer;
}

.detail-text {
  color: #004ea8;
  font-size: 12px;
  font-weight: 500;
  font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
}

.detail-dots {
  display: flex;
  flex-direction: column;
  margin-left: 4px;
}

.dot {
  display: block;
  width: 3px;
  height: 3px;
  background-color: #004ea8;
  border-radius: 50%;
  margin-bottom: 2px;
}

.popover-content p {
  margin: 8px 0;
  font-size: 14px;
  line-height: 1.5;
}

.popover-content p:first-of-type {
  padding-right: 10px;
}

.alert-dialog{
  .top{
    img{
      width: 100px;
      margin-left: calc(50% - 50px);
    }
  }
}

.alert-dialog-content {
  font-size: 18px;
  font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
  line-height: 30px;
  color: #333333;
  text-align: center;
  margin-top: 30px;
}
.alert-dialog-item{
  text-align: center;
  color: #333333;
  font-size: 20px;
  margin: 10px 0 0 0;
  .normal{
    color: #F68621;
  }
  .serious{
    color: #DC362E;
  }
}
</style>
