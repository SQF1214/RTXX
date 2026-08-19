<template>
  <div class="dashboard">
    <div class="center-row">
      <el-card>
        <div class="warn-info">
          今日设备预计生产时间：
          {{ producTime }} 
          小时</div>
        <el-row class="chart-list" :gutter="12">
          <div
            style="width: 55%; height: 100%; display: flex; flex-wrap: wrap;"
          >
            <el-col
              :span="8"
              class="card-col left"
              v-for="(item, index) in chartList"
              :key="item.id"
            >
              <div class="chart-item">
                <div class="chart-title" :style="{ 'font-size': lan=='zh'?'20px':'16px' }">
                  {{ item.title }}
                  <span style="font-size: 12px;">({{ item.unit }})</span>
                </div>
                <ConsumeChart
                  :expected="item.expected"
                  :actual="item.actual"
                  :max="item.max"
                />
                <div class="item-title">
                  <div class="tit">
                    <span>{{index==0?'预计能耗':'预计消耗'}}：</span>
                    <span class="black-font">{{
                      item.expected +  ' ' + item.unit
                    }}</span>
                  </div>
                  <div class="tit">
                    <span>{{index==0?'实际能耗':'实际消耗'}}：</span>
                    <span
                      :class="
                        item.actual > item.expected ? 'red-font' : 'green-font'
                      "
                      >{{ item.actual + ' ' + item.unit }}</span
                    >
                  </div>
                </div>
              </div>
            </el-col>
          </div>
          <div
            style="width: 45%; height: 100%; display: flex; flex-wrap: wrap;"
          >
            <el-col :span="12" class="card-col-long left" style="flex: 4">
              <div class="chart-item">
                <div class="chart-title" :style="{ 'font-size': lan=='zh'?'20px':'16px' }">
                  主电机能耗
                </div>
                <div class="chart-content">
                  当前SKU:<span
                    style="font-size: 16px; font-weight: 700; color:black"
                    >{{ sku }}</span
                  >
                </div>
                <div class="count-area">
                  <div class="count-item">
                    <div>{{ energyNow.toFixed(2) }}</div>
                    <div>当前（kwh）</div>
                  </div>
                  <div class="count-item">
                    <div>{{ Number(energyMonth).toFixed(2) }}</div>
                    <div>三十日平均（kwh）</div>
                  </div>
                </div>
              </div>
            </el-col>
            <el-col :span="12" class="card-col-long left" style="flex: 5">
              <div class="chart-item pie-item">
                <div class="chart-title" :style="{ 'font-size': lan=='zh'?'20px':'16px' }">
                  今日已生产
                </div>
                <div class="left-num">
                  <div class="count-item">
                    <div
                      style="font-size: 28px; font-weight: 700; color: #333333;"
                    >
                      {{ gt }}
                      <img
                        style="width: 15px;"
                        src="@/assets/images/red-up.png"
                        alt=""
                      />
                    </div>
                    <div
                      style="font-weight: 400;font-size: 14px;color: #666666;"
                    >
                      能耗高于三十日平均
                    </div>
                  </div>
                  <div class="count-item">
                    <div
                      style="font-size: 28px; font-weight: 700; color: #333333;"
                    >
                      {{ lt }}
                      <img
                        style="width: 15px;"
                        src="@/assets/images/green-down.png"
                        alt="icon"
                      />
                    </div>
                    <div
                      style="font-weight: 400;font-size: 14px;color: #666666;"
                    >
                      能耗低于三十日平均
                    </div>
                  </div>
                </div>
                <div class="pie-chart">
                  <PieChart :higher="gt" :lower="lt" />
                </div>
              </div>
            </el-col>
          </div>
        </el-row>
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
              <span>{{ getValue(item.value, item.key) }} {{ getUnit(item.key) }}</span>
            </p>
          </template>

          <template v-if="point.latestData?.length > 0">
            <p v-for="latest in point.latestData">
              <i>{{ getName(latest.dataPointId) + ' ' }} 实时值:</i>
              <span>{{ getValue(latest.value) }} {{ getUnit(latest.dataPointId) }}</span>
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
    </div>

    <div class="bottom-row">
      <div class="svg-card">
        <el-card>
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
            <svg
              ref="svgElement"
              :viewBox="`0 0 ${bgImageSize.width} ${bgImageSize.height}`"
              preserveAspectRatio="xMidYMid meet"
            >
              <g id="transform-group" :transform="transformString">
                <image
                  x="0"
                  y="0"
                  :width="bgImageSize.width"
                  :height="bgImageSize.height"
                  :href="backgroundImage"
                />
                <g v-for="point in validPoints" :key="point.id">
                  <image
                    :data-status="point.status"
                    :x="point.x + 30"
                    :y="point.y + 20"
                    width="18"
                    height="18"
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
      </div>
      <div class="trend-card">
        <el-card>
          <div class="trend-area">
            <!-- <div class="trend-title">
              <img src="@/assets/images/title-left-icon.png" alt="" />
              能耗趋势(锅平均)
            </div> -->
            <div class="title">
              <img
                class="title-icon"
                src="../../../../assets/images/title-icon.png"
                alt=""
              />
              <div class="title-text">能耗趋势</div>
            </div>
            <div class="alert-tabs">
              <div
                class="alert-tab"
                :class="{ active: cycle === 'day' }"
                @click="changeCycleType('day')"
              >
                今日
              </div>
              <div
                class="alert-tab"
                :class="{ active: cycle === '15' }"
                @click="changeCycleType('15')"
              >
                15日
              </div>
            </div>
          </div>
          <div class="chart-area">
            <div style="width: 100%; height:100%;" v-loading="loading.loading1">
              <TrendBarChart
                :series-data="elecData"
                :series-names="['电力能耗','锅平均']"
                :xLabels="elecLabels"
                :name="'电能消耗趋势(kwh)'"
                :left="this.lan=='zh'? -60 : -120"
              />
            </div>
            <div style="width: 100%; height:100%;" v-loading="loading.loading2">
              <TrendBarChart
                :series-data="steamData"
                :series-names="['蒸汽消耗', '锅平均']"
                :xLabels="steamLabels"
                :left="this.lan=='zh'? -80 : -150"
                :name="'蒸汽消耗趋势(吨)'"
              />
            </div>
            <div style="width: 100%; height:100%;" v-loading="loading.loading3">
              <TrendBarChart
                :series-data="caData"
                :series-names="['压缩空气消耗', '锅平均']"
                :xLabels="caLabels"
                :left="this.lan=='zh'? -70 : 150"
                :name="'压缩空气消耗趋势(CF)'"
              />
            </div>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script>
import { getElecPerBacth, getCaPerBacth, getEnergyPerBacth, getEnergyAnalysis } from '@/api/analyse/index.js'
import ConsumeChart from './ConsumeChart.vue'
import PieChart from './PieChart.vue'
import TrendBarChart from './TrendBarChart.vue'
import PointTooltip from './PointTooltip.vue'
import { debounce } from 'lodash'
import moment from 'moment'
import { mapGetters } from 'vuex'
import { listSensorAlarm, getEnergyData } from '@/api/equipment'
import { energyConsumptionPage } from '@/api/config/rtem'
export default {
  name: 'EnergyView',
  components: {
    ConsumeChart,
    PieChart,
    TrendBarChart,
    PointTooltip,
  },
  data() {
    return {
      points: [],
      currentPop: null,
      bgImageSize: { width: 540, height: 500 },
      pointIcon: require('@/assets/images/point-icon.png'),
      transform: { x: -120, y: -80, scale: 1.4 },
      backgroundImage: require('@/assets/svgs/mixer.svg'),
      panning: false,
      startPanX: 0,
      startPanY: 0,
      lastWheelTime: 0,
      windowWidth: window.innerWidth,
      resizeObserver: null,
      tooltipPositions: {},
      activePoints: [],
      cycle: 'day', // 选择的周期类型
      chartList: [
        {
          id: 1,
          title: '电能消耗',
          unit: 'kwh',
          actual: 0,
          expected: 0,
          max: 40000,
        },
        {
          id: 2,
          actual: 0,
          title: '蒸汽消耗',
          unit: '吨',
          expected: 0,
          max: 3,
        },
        {
          id: 3,
          actual: 0,
          title: '压缩空气消耗',
          unit: 'CF',
          expected: 0,
          max: 600000,
        },
      ],
      typeList: [{ id: 1 }, { id: 2 }],

      compressionAir: 0,
      energyMonth: 0,
      energyNow: 0,
      gt: 0,
      hard: 0,
      lt: 0,
      power: 0,
      producTime: 24,
      pmStartTime: null,
      pmEndTime: null,
      sku: '',
      soft: 0,
      steam: 0,
      loading: {
        loading1: true,
        loading2: false,
        loading3: false,
      },
      elecData: [[],[]],
      elecLabels: [],
      steamData: [[], []],
      steamLabels: [],
      caData: [[], []],
      caLabels: [],
      timer: null
    }
  },
  computed: {
    transformString() {
      return `translate(${this.transform.x}, ${this.transform.y}) scale(${
        this.transform.scale
      })`
    },
    // 只包含有效坐标的点
    validPoints() {
      return this.points.filter((point) => !isNaN(point.x) && !isNaN(point.y))
    },
    ...mapGetters(['lan']),
  },
  mounted() {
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

    this.getListSensorAlarm()
    this.fetchEnergyData()
    this.getChartData()

    this.timer = setInterval(() => {
      this.getListSensorAlarm()
      this.fetchEnergyData()
      this.getChartData()
    }, 60000) // 每60秒刷新一次

  },

   beforeDestroy() {
    if (this.resizeObserver) {
      this.resizeObserver.disconnect()
    }
    if (this.timer) {
      clearInterval(this.timer)
    }
  },

  methods: {

    toAlertDetail(row) {
      const obj = JSON.stringify({
        alarmLogId: row.alarmLogId,
      })
      window.open(
        `${window.location.origin}/#/alert/currentAlertDetail?data=${obj}`,
        '_blank'
      )
    },

    initTime(time){
			if(this.cycle=== 'day'){
				return moment(new Date(time)).format('HH:mm')
			}else{
        return moment(new Date(time)).format('MM-DD')
      }
    },

    changeCycleType(type) {
      if(this.cycle === type){
        return
      }
      this.cycle = type
      this.getChartData()
    },

    getDayTime(){
      if(this.cycle==='day'){
        const start = moment(new Date()).format('YYYY-MM-DD 00:00:00')
        const end = new Date()
        return [start, end]
      }else{
        const start = moment(new Date(new Date().getTime() - 15 * 24 * 60 * 60 * 1000)).format('YYYY-MM-DD 00:00:00')
        const end = new Date()
        return [start, end]
      }
    },

    getChartData(){
      this.getElecData()
      this.getSteamData()
      this.getCaData()
    },

    // 获取电力消耗
    getElecData(){
      this.elecData[0] = []
      this.elecData[1] = []
      this.elecLabels = []
			this.loading.loading1 = true
      const times = this.getDayTime()
			let startTime = new Date(times[0])
			let endTime = new Date(times[1])
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
			getElecPerBacth({
				startTime: startTime,
				endTime: endTime,
				type: this.cycle === 'day' ? 'hour' : 'day'  // 固定按天
			}).then(res=>{
        this.loading.loading1 = false
        if(res.data?.chartData?.length > 0){
          res.data.chartData.forEach(item=>{
            this.elecData[0].push(item.totalEnergy.toFixed(2))
            this.elecData[1].push(item.energyPerBatch.toFixed(2))
            this.elecLabels.push(this.initTime(item.time))
          })
        }
				
			}).catch(err=>{
				this.loading.loading1 = false
			})
		},

    // 获取蒸汽消耗
    getSteamData(){
      this.steamData[0] = []
      this.steamData[1] = []
      this.steamLabels = []
			this.loading.loading2 = true
      const times = this.getDayTime()
      
			let startTime = new Date(times[0])
			let endTime = new Date(times[1])
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
			getEnergyPerBacth({
        metric: 'P-M-4-STEAM-TCUTotal',
				startTime: startTime,
				endTime: endTime,
				type: this.cycle === 'day' ? 'hour' : 'day'  // 固定按天
			}).then(res=>{
        this.loading.loading2 = false
        if(res.data?.chartData?.length > 0){
          res.data.chartData.forEach(item=>{
            this.steamData[0].push(item.totalEnergy.toFixed(2))
            this.steamData[1].push(item.energyPerBatch.toFixed(4))
            this.steamLabels.push(this.initTime(item.time))
          })
        }
				
			}).catch(err=>{
				this.loading.loading2 = false
			})
		},

     // 获取压缩空气消耗
    getCaData(){
      this.caData[0] = []
      this.caData[1] = []
      this.caLabels = []
			this.loading.loading3 = true
      const times = this.getDayTime()
      
			let startTime = new Date(times[0])
			let endTime = new Date(times[1])
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
			getCaPerBacth({
				startTime: startTime,
				endTime: endTime,
				type: this.cycle === 'day' ? 'hour' : 'day'  // 固定按天
			}).then(res=>{
        this.loading.loading3 = false
        if(res.data?.chartData?.length > 0){
          res.data.chartData.forEach(item=>{
            this.caData[0].push(item.totalEnergy.toFixed(2))
            this.caData[1].push(item.energyPerBatch.toFixed(2))
            this.caLabels.push(this.initTime(item.time))
          })
        }
				
			}).catch(err=>{
				this.loading.loading3 = false
			})
		},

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


    getName(id) {
      if (!id) return '';
      // 映射表，支持扩展
      const nameMap = [
        { key: 'Pressure', name: '机头压力' },
        { key: 'PH-1', name: 'PH1' },
        { key: 'PH-2', name: 'PH2' },
        { key: 'Current-Unbalance', name: '电流三项不平衡度' },
        { key: 'Voltage-Unbalance', name: '电压三项不平衡度' },
        { key: 'Current', name: '机头电流' },
        { key: '-VA', name: 'A相电压' },
        { key: '-V1', name: 'A相电压' },
        { key: '-VB', name: 'B相电压' },
        { key: '-V2', name: 'B相电压' },
        { key: '-VC', name: 'C相电压' },
        { key: '-V3', name: 'C相电压' },
        { key: '-I1', name: 'A相电流' },
        { key: '-I2', name: 'B相电流' },
        { key: '-I3', name: 'C相电流' },
        { key: '-KWH', name: '总能耗' },
        { key: '-Hum', name: '湿度' },
        { key: 'Temp', name: '温度' },
        { key: 'CA-RAM-Flowrate', name: '压缩空气流速' },
        { key: '-CA-', name: '压缩空气' },
        { key: 'sku', name: 'SKU' },
        { key: 'potNumber', name: '锅号' },
        { key: 'currentEnergy', name: '本锅能耗' },
        { key: 'avgEnergy', name: '30日平均能耗' },
      ];
      const found = nameMap.find(item => id.includes(item.key));
      return found ? found.name : id;
    },

   getUnit(id) {
      if (!id) return '';
      const unitMap = [
        { key: 'Unbalance', unit: '%' },
        { key: 'Pressure', unit: 'Bar' },
        { key: 'PH', unit: 'pH' },
        { key: 'Current', unit: 'A' },
        { key: '-I', unit: 'A' },
        { key: '-V', unit: 'V' },
        { key: 'ELE-CAB', unit: 'V' },
        { key: '-Hum', unit: '%' },
        { key: '-KWH', unit: 'Kwh' },
        { key: 'Temp', unit: '℃' },
        { key: '-Flowrate', unit: 'CFM' },
        { key: '-CA-', unit: 'CF' },
        { key: '-TCUTotal', unit: 't' },
        { key: '-TCU', unit: 't/hour' },
        { key: 'Energy', unit: 'kwh' }
      ];
      const found = unitMap.find(item => id.includes(item.key));
      return found ? found.unit : '';
    },

    statusClass(status) {
      return {
        pending: status == 1,
        confirmed: status == 2,
        'to-close': status == 3,
        closed: status == 4,
      }
    },

    // 获取当日能耗
    async getTodayEnergy(metric){
      let startTime = new Date(moment(new Date()).format('YYYY-MM-DD 00:00:00'))
			let endTime = new Date()
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
      const { data } = await getEnergyAnalysis({
        index: 'device_metrics_electricity',
        metric: metric,
				startTime: startTime,
				endTime: endTime,
				type: 'day'  // 固定按天
			})
      return data?.chartData || []
    },

    calcExpectedNum(type, num, producTime, excludeStartTime, excludeEndTime) {
      const per = num / 24
      const now = new Date();
      const hours = now.getHours() + now.getMinutes() / 60;
      
      // Calculate the number of hours that have passed today, excluding the specified time range
      let excludedHours = 0;
      if (excludeStartTime && excludeEndTime) {
        excludeStartTime = new Date(excludeStartTime);
        excludeEndTime = new Date(excludeEndTime);
        const excludeStartHours = excludeStartTime.getHours() + excludeStartTime.getMinutes() / 60;
        const excludeEndHours = excludeEndTime.getHours() + excludeEndTime.getMinutes() / 60;
        excludedHours = Math.max(0, Math.min(excludeEndHours, hours) - Math.max(excludeStartHours, 0));
      }
      
      const result = Number((hours - excludedHours) * 10) / 10;
      if(type == 2){
        return Number((result * per).toFixed(2));
      }else{
        return Number((result * per).toFixed(0));
      }
      
    },

    getHours(){
      const now = new Date();
      const hours = now.getHours() + now.getMinutes() / 60;
      const result = Math.round(hours * 10) / 10;
      return result
    },


    // 获取能耗数据
    fetchEnergyData() {
      getEnergyData()
        .then(async (response) => {
          if (response.code === '0000') {
            
            this.energyMonth = response.data.energyMonth || 0
            this.energyNow = response.data.energyNow || 0
            this.lt = response.data.lt || 0
            this.gt = response.data.gt || 0
            this.sku = response.data.sku || ''
            this.hard = response.data.hard || 0
            this.soft = response.data.soft || 0
            this.producTime = response.data.producTime || 24
            this.pmStartTime = response.data.pmStartTime || null
            this.pmEndTime = response.data.pmEndTime || null

             // 处理返回的数据
            const { data } =  await energyConsumptionPage()
            if(data?.records?.length > 0){
              data.records.forEach(item=>{
                const num = Number((item.consumption * item.coefficient).toFixed(2))
                if(item.type==1){
                  this.chartList[0].expected = this.calcExpectedNum(item.type, num, this.producTime, this.pmStartTime, this.pmEndTime)
                  this.chartList[0].max = Number((num / 24 * this.producTime * 1.2).toFixed(1))
                }else if(item.type == 2){
                  this.chartList[1].expected = this.calcExpectedNum(item.type, num, this.producTime, this.pmStartTime, this.pmEndTime)
                  this.chartList[1].max = Number((num / 24 * this.producTime * 1.2).toFixed(1))
                }else{
                  this.chartList[2].expected = this.calcExpectedNum(item.type, num, this.producTime, this.pmStartTime, this.pmEndTime)
                  this.chartList[2].max = Number((num / 24 * this.producTime * 1.2).toFixed(1))
                }
              })
            }

            // 获取蒸汽实际能耗数据
            const steamArr = await this.getTodayEnergy('P-M-4-STEAM-TCUTotal')
            this.chartList[1].actual = steamArr.length > 0 ? Number(Number(steamArr[0].value).toFixed(2)) : 0

            // 获取压缩空气实际能耗数据
            const caArr = await this.getTodayEnergy('P-M-4-CA-RAM')
            this.chartList[2].actual = caArr.length > 0 ? Number(Number(caArr[0].value).toFixed(0)) : 0


            // 获取蒸汽实际能耗数据
            const elecArr = await this.getTodayEnergy('P-M-4-Electricity-TR402-KWH')
            this.chartList[0].actual = elecArr.length > 0 ? Number(Number(elecArr[0].value).toFixed(0)) : 0


          } else {
            this.$message.error('获取能耗数据失败: ' + response.msg)
          }
        })
        .catch((error) => {
          this.$message.error('获取能耗数据出错: ' + error.message)
        })
    },

    // 获取传感器告警列表
    getListSensorAlarm() {
      listSensorAlarm()
        .then((res) => {
          if (res.code === '0000') {
            this.alarmData = res.data
            this.points = this.parseAlarmData(res.data)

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
    // 解析告警数据
    parseAlarmData(alarmData) {
      const points = []
      const positionMap = new Map()
      const rtemEnum = ['117', '123', '113', '127', '130']

      alarmData.forEach((item) => {
        const sensorType = Object.keys(item)[0]
        const sensors = item[sensorType]

        if(rtemEnum.includes(sensorType)){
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
                const data = JSON.parse(sensor.alarmData || '{}')
                alarmItems = Object.entries(data).map(([key, value]) => ({
                  key,
                  value,
                }))
              } else if (sensor.alarmData) {
                alarmItems = [{ key: '告警', value: sensor.alarmData }]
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
              latestData: this.parsedLatestData(sensor.latestData),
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

    parsedLatestData(data) {
      if (!data) return null;
      try {
        let latestData = JSON.parse(data);
        return latestData.filter(item=> this.filterData(item.dataPointId));
      } catch (e) {
        console.error("解析latestData失败:", e);
        return null;
      }
    },

    filterData(id){
      // 不显示CA总消耗，Steam总消耗，电表总功率
      if(id==='P-M-4-CA-RAM' || id==='P-M-4-CA-Other') return false

      const filter = ['-STEAM-TCUTotal', '-KWH']
      const found = filter.find(item => id.includes(item));
      return found ? false : true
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

    resetTransform() {
      this.transform = { x: -120, y: -80, scale: 1.4 }
      this.updateTransform()
      this.updateAllTooltipPositions()
      this.updateAllPopovers()
      this.validPoints.forEach((point) => {
        point.visible = false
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
      let file = 'Electricity'
      if (id.includes('Electricity')) {
        file = 'meter'
      } else if (id.includes('-CA-')) {
        file = 'ca'
      } else if (id.includes('Steam')) {
        file = 'steam'
      } else if (id.includes('-Temp-Fl')) {
        file = 'tempAndHum'
      } else if (id.includes('-Temp-')) {
        file = 'temperature'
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
        x: screenPoint.x - containerRect.left + scrollX + 120,
        y:
          screenPoint.y -
          containerRect.top +
          scrollY - 20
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
      console.log('showRealValuePopover', point)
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
        70}px`
      triggerRef.style.top = `${screenPoint.y -
        containerRect.top +
        scrollY +
        340}px`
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
    }
  },
}
</script>

<style lang="scss" scoped>
.popover-content{
  p {
    display: flex;
    font-size: 12px;
    line-height: 2;
    margin: 0;
    color: #555555;
    font-family: 'Barlow-Regular', Arial, Helvetica, sans-serif;
    i {
      display: block;
      font-style: normal;
      padding-right: 10px;
    }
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
}
.dashboard {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}
.center-row {
  width: 100%;
  flex: 0 0 auto;
  height: 33vh;
  margin-bottom: 16px;
  position: relative;
}
.bottom-row {
  height: calc(48vh - 10px);
  flex: 0 0 auto;
  display: flex;
  gap: 16px;
  .svg-card {
    flex: 1 1 0%;
    min-width: 0px;
  }
  .trend-card {
    // flex: 1;
     flex: 1 1 0%;
     min-width: 0px;
    /deep/ .el-card__body {
      padding: 0px 20px 6px !important;
    }

    .trend-area {
      display: flex;
      align-items: center;
      justify-content: space-between;
      .title {
        display: flex;
        gap: 8px;
        img{
          width: 16px;
          height: 16px;
        }
      }
      .trend-title{
        line-height: 20px;
        font-family: "Barlow-Bold", Arial, Helvetica, sans-serif;
      }
      .title-text {
        font-weight: 600;
        font-size: 16px;
        color: #333333;
        text-align: left;
        font-style: normal;
        text-transform: none;
      }
    }
    .chart-area{
      height: calc(100% - 50px);
      display: flex;
      flex-direction: column;
      div{
        flex: 1;
      }
    }
  }
}
.el-card {
  height: 100%;
}
:deep(.el-card__body) {
  height: 100% !important;
}
.warn-info {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 30px;
  background: rgba(59, 116, 230, 0.38);
  border-radius: 3px 3px 0px 0px;
  font-family: 'Barlow-Regular', Arial, Helvetica, sans-serif;
  font-weight: 600;
  font-size: 14px;
  color: #1a46f5;
  display: flex;
  align-items: center;
  padding-left: 20px;
  overflow-y: auto;
}
.chart-list {
  display: flex;
  flex-wrap: wrap;
  margin-top: 35px;
  position: relative;
  height: calc(100% - 20px);
}

.card-col {
  flex: 1;
}
.chart-item {
  background: rgba(0, 78, 168, 0.03);
  min-width: 0;
  overflow: hidden;
  border-radius: 8px;
  margin-bottom: 10px;
  height: 90%;
  position: relative;
  .left-num {
    width: 50%;
    height: 70%;
    margin-top: 50px;
    display: flex;
    flex-direction: column;
    justify-content: space-around;
    margin-left: 20px;
    .count-item{
       display: flex;
      flex-direction: column;
      
      align-items: center;
      font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
      font-weight: 400;
      font-size: 14px;
      color: #666666;
      div:first-child {
        width: 100%;
        text-align: left;
        font-size: 28px;
        font-weight: 700;
        color: #333333;
        margin-bottom: 4px;
      }
    }
  }
  .pie-chart {
    width: 50%;
    height: 100%;
  }
}
.pie-item {
  display: flex;
  flex-direction: row;
}
.chart-title {
  width: calc(100% - 30px);
  position: absolute;
  word-break:break-all;
  top: 10px;
  left: 20px;
  font-weight: 400;
  font-size: 20px;
  color: rgba(0, 0, 0, 0.5);
  font-family: 'Barlow-Regular', Arial, Helvetica, sans-serif;
}
.chart-content {
  width: 100%;
  margin-left: 20px;
  padding-top: 50px;
  color: #666666;
}
.count-area {
  display: flex;
  justify-content: space-around;
  margin-top: 5vh;
  text-align: left;
  .count-item {
    display: flex;
    flex-direction: column;
    
    align-items: center;
    font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
    font-weight: 400;
    font-size: 14px;
    color: #666666;
    div:first-child {
      width: 100%;
      text-align: left;
      font-size: 28px;
      font-weight: 700;
      color: #333333;
      margin-bottom: 4px;
    }
  }
}

.item-title {
  width: 100%;
  position: absolute;
  bottom: 10px;
  left: 50%;
  transform: translateX(-50%);
  font-family: 'Barlow-Regular', Arial, Helvetica, sans-serif;
  font-weight: 400;
  font-size: 14px;
  color: #666666;
  text-align: center;
  .tit{
    display: flex;
    align-items: center;
    justify-content:space-between;
    font-size: 12px;
    span{
      flex: 1;
    }
  }
  .black-font {
    font-weight: 700;
    font-size: 20px;
    color: #004EA8;
  }
  .green-font {
    font-weight: 700;
    font-size: 20px;
    color: #8dc63f;
  }
  .red-font {
    font-weight: 700;
    font-size: 20px;
    color: #dc362e;
  }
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
  // flex: 1 1 0%;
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
  border-radius: 8px 0 0 8px;
}

.svg-container {
  width: 100%;
  height: 100%;
  // overflow: hidden;
  /* background-color: #f8f9fa; */
  position: relative;
  /* border: 1px solid #ebeef5; */
  border-radius: 4px;
  .reset-btn {
    position: absolute;
    top: 0px;
    left: 10px;
    z-index: 10;
    font-size: 12px;
    padding: 2px 4px;
  }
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
</style>
