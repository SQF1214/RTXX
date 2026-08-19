<template>
  <div class="dashboard">
    <!-- 设备停机分析卡片 -->
    <el-card class="map-card">
      <div class="title-container">
        <div class="title">
          <img class="title-icon" src="../../../../assets/images/title-icon.png" alt="logo" />
          <div class="title-text">设备停机分析</div>
        </div>
        <div class="alert-tabs">
          <div class="alert-tab" :class="{ active: runtimeCycle === 'day' }" @click="changeRuntimeCycle('day')">
            日
          </div>
          <div class="alert-tab" :class="{ active: runtimeCycle === 'week' }" @click="changeRuntimeCycle('week')">
            周
          </div>
          <div class="alert-tab" :class="{ active: runtimeCycle === 'month' }" @click="changeRuntimeCycle('month')">
            月
          </div>
        </div>
      </div>
      <div class="chart-container">
        <div class="chart-section">
          <div class="info-item">
            <div class="info-label">总运行时间</div>
            <div class="info-value">{{ powerOnRate.toFixed(2) }} <span>&nbsp;&nbsp;%</span></div>
            <el-progress :percentage="powerOnRate" :stroke-width="16" style="width: 100%;margin-top: 10px;"
              :show-text="false" color="#004EA8"></el-progress>
          </div>
          <div class="chart-box">
            <RuntimeChart v-if="runtimeData.length>0" ref="runtimeChart" :chart-data="runtimeData" :chart-type="'runtime'"
              :cycle-type="runtimeCycle" :auto-resize="true" />
            <div v-else class="nodata">
              <h3>无数据</h3>
            </div>
          </div>
        </div>
        <div class="chart-section">
          <div class="info-item">
            <div class="info-label">小停机总次数</div>
            <div class="info-value">{{ smallDownNum }} &nbsp;&nbsp;<span>次</span></div>
            <el-progress :percentage="100" :stroke-width="16" style="width: 100%;margin-top: 10px;" :show-text="false"
              color="#ADCAEE"></el-progress>
            <div class="export" @click="exportShutDownData" v-if="smallDownNum>0">
              明细导出
              <img src="@/assets/imgs/_export.png" alt="logo"  />
            </div>
          </div>
          <div class="chart-box">
            <RuntimeChart v-if="downtimeData.length>0" ref="downtimeChart" :chart-data="downtimeData" :chart-type="'downtime'"
              :cycle-type="runtimeCycle" :auto-resize="true" />
            <div v-else class="nodata">
              <h3>无数据</h3>
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 报警分布分析卡片 -->
    <el-card class="map-card">
      <div class="title-container">
        <div class="title" style="flex:1">
          <img class="title-icon" src="../../../../assets/images/title-icon.png" alt="logo" />
          <div class="title-text">报警部件分布分析</div>
        </div>
        <div class="title" style="flex:1">
          <img class="title-icon" src="../../../../assets/images/title-icon.png" alt="logo" />
          <div class="title-text">报警故障模式分布分析</div>
        </div>
      </div>
      <div class="chart-container">
        <div class="chart-section">
          <div class="chart-box">
            <PieChart ref="alertPieChart" :raw-chart-data="alertDistributionData" :height="'300px'" :auto-resize="true"
              @legendSelectChanged="handlePieLegendSelect" />
          </div>
          <div class="chart-box">
            <BarChart ref="alertBarChart" :chart-data="alarmByFailMode" :height="'320px'" :auto-resize="true" />
          </div>
        </div>
      </div>
    </el-card>
    <!-- 报警趋势分析卡片 -->
    <el-card class="map-card">
      <div class="title-container">
        <div class="title">
          <img class="title-icon" src="../../../../assets/images/title-icon.png" alt="" />
          <div class="title-text">报警趋势分析</div>
          <el-select v-if="eName" clearable v-model="subPartName" placeholder="请选择子部件" @change="fetchAlarmTrendData">
            <el-option v-for="item in subPartList" :key="item.id" :label="item.value" :value="item.id" />
          </el-select>
        </div>
        <div class="alert-tabs">
          <div class="alert-tab" :class="{ active: alertCycle === 'day' }" @click="changeAlertCycle('day')">
            日
          </div>
          <div class="alert-tab" :class="{ active: alertCycle === 'week' }" @click="changeAlertCycle('week')">
            周
          </div>
          <div class="alert-tab" :class="{ active: alertCycle === 'month' }" @click="changeAlertCycle('month')">
            月
          </div>
        </div>
      </div>
      <div class="chart-container" v-loading="indicatorList.length === 0">
        <div class="type-list" v-if="indicatorList.length>0">
          <div class="type-item" :class="{ active: (level == 1 || level == 2)  && level == (index-1) }" v-for="(item, index) in indicatorList" :key="item.type" @click="handleIndicatorClick(index)">
            <div class="item-type">{{ item.type }}</div>
            <div
              style="display: flex;flex-direction: row; justify-content: space-between; align-items: center; width: 90%;">
              <div class="item-value">{{ item.value }} <span style="color: #666666;font-size: 14px;"
                  v-if="item.allTotal">/{{ item.allTotal }}</span></div>
              <div class="item-compare" :style="{ color: '#666666' }">
                {{ item.compare ? Math.abs(item.compare) + '%' : '' }}
              </div>
            </div>

            <el-progress :percentage="item?.progress || 0" :stroke-width="16" :show-text="false"
              :color="progressColors[index]" style="margin:10px 15px 0;" />
          </div>
        </div>
        <div class="chart-section">
          <div class="chart-box">
            <TrendChart v-if="alertTrendData.length>0" ref="trendChart" :barColor="barColor" :chart-data="alertTrendData" :chart-type="'runtime'" :cycle-type="alertCycle"
              :auto-resize="true" />
            <div v-else class="nodata">
              <h3>无数据</h3>
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 报警处置分析卡片 -->
    <el-card class="map-card">
      <div class="disposal-container">
        <div class="card-left">
          <div class="title-container">
            <div class="title">
              <img class="title-icon" src="../../../../assets/images/title-icon.png" alt="" />
              <div class="title-text">报警处置分析</div>
              <el-select v-if="eName" clearable v-model="subPartName1" placeholder="请选择子部件" @change="fetchAlarmHandCountData">
                <el-option v-for="item in subPartList" :key="item.id" :label="item.value" :value="item.id" />
              </el-select>
            </div>
          </div>
          <div class="info-container">
            <div class="info-item">
              <div class="info-label">平均响应时间</div>
              <div class="info-value nom-t">{{ avgResponseTime }} <span>分钟</span></div>
            </div>
            <div class="info-item">
              <div class="info-label">平均恢复时间</div>
              <div class="info-value nom-t">{{ avgRecoveryTime }}<span>分钟</span></div>
            </div>
            <div class="info-item">
              <div class="info-label">平均关闭时间</div>
              <div class="info-value nom-t">{{ avgCloseTime }}<span>分钟</span></div>
            </div>
            <div class="info-item">
              <div class="info-label">平均总计时间</div>
              <div class="info-value nom-t">{{ avgResponseTime + avgRecoveryTime + avgCloseTime }}<span>分钟</span></div>
            </div>
          </div>
        </div>
        <div class="card-right">
          <div class="title-container">
            <div class="title">
              <img class="title-icon" src="../../../../assets/images/title-icon.png" alt="" />
              <div class="title-text">报警处置排名</div>
            </div>
          </div>
          <div class="right">
            <div class="item">报警确认</div>
            <div class="item">报警恢复</div>
            <div class="item">报警关闭</div>
          </div>
          <div class="chart-container">
            <div class="chart-box">
              <RankChart ref="rankChart" :chart-data="alertRankData" :height="'390px'" :auto-resize="true" />
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- MTTR -->
    <el-card class="map-card">
      <div class="disposal-container" style="height: 250px;">
        <div class="card-left f1">
          <div class="title-container">
            <div class="title">
              <img class="title-icon" src="../../../../assets/images/title-icon.png" alt="" />
              <div class="title-text">MTTR分析</div>
            </div>
          </div>
          <div class="info-container">
            <mttrChart
              ref="mttrChart"
              :chart-data="mttrData"
              :auto-resize="true"
              v-if="mttrData?.xData?.length > 0"
            />
          </div>
        </div>
        <div class="card-right f1">
          <div class="title-container">
            <div class="title">
              <img class="title-icon" src="../../../../assets/images/title-icon.png" alt="" />
              <div class="title-text">MTTR明细</div>
            </div>
          </div>
          <div class="chart-container">
            <el-table
              :data="mttrTableData"
              header-align="center"
              max-height="200"
              style="width: 100%;">
              <el-table-column
                header-align="center"
                align="center"
                prop="name"
                label="班组"
                width="180">
              </el-table-column>
              <el-table-column
                header-align="center"
                align="center"
                prop="value"
                label="MTTR时间(分钟)">
              </el-table-column>
              <el-table-column
                header-align="center"
                align="center"
                prop="count"
                label="报警次数">
              </el-table-column>
            </el-table>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script>
import { listMetrics, alarmDistribution, getAlarmByEname, getAlarmTrend, getAlarmHandCount, mttrAnalyse } from '@/api/alert/alarmAnalysis'
import { getCondition } from '@/api/alert/currentAlert'
import dictMap from '@/assets/lang/dict.js'
// 引入子组件
import RuntimeChart from './components/RuntimeChart.vue'
import PieChart from './components/PieChart.vue'
import BarChart from './components/BarChart.vue'
import TrendChart from './components/TrendChart.vue'
import RankChart from './components/RankChart.vue'
import mttrChart from './components/mttrChart.vue'
import moment from 'moment'
import { mapGetters } from 'vuex'
import { exportExecl } from '@/utils/export.js'

export default {
  name: 'RTMC',
  components: {
    RuntimeChart,
    PieChart,
    BarChart,
    TrendChart,
    RankChart,
    mttrChart
  },
  props: {
    startTime: {
      type: String,
      default: ''
    },
    endTime: {
      type: String,
      default: ''
    }
  },
  data() {
    return {
      subPartList: [],
      runtimeCycle: 'day',
      alertCycle: 'day',
      avgResponseTime: 0,   // 平均响应时间（分钟）
      avgRecoveryTime: 0,  // 平均恢复时间（分钟）
      avgCloseTime: 0,     // 平均关闭时间（分钟）
      powerOnRate: 0,
      smallDownNum: 0,
      runTime_day: [],
      runTime_week: [],
      runTime_month: [],
      smallDownNum_day: [],
      smallDownNum_week: [],
      smallDownNum_month: [],
      currentFilter: null,   // 当前选中的图例名称
      subPartName: '',//第一个子部件名称
      subPartName1: '',//第二个子部件名称
      eName: '',
      alertDistributionData: [],
      alertRankData: {
        yAxisData: [],
        series: [],
        date: [],
        ids: []
      },
      indicatorList: [],
      progressColors: ['#004EA8', '#ADCAEE', '#F68621', '#DC362E'],
      alertDayData: [],
      alertMonthData: [],
      alertWeekData: [],
      alarmByFailMode: [],
      mttrData: { xData: [], seriesData: [] },
      mttrTableData: [],
      level: null,
      barColor: '#004EA8'
    }
  },

  watch: {
    startTime: {
      handler(newVal) {
        this.getList()
      },
      deep: true,
      immediate: true,
    },
  },

  computed: {
    ...mapGetters(['lan']),
    runtimeData() {
      switch (this.runtimeCycle) {
        case 'day': return this.runTime_day;
        case 'week': return this.runTime_week;
        case 'month': return this.runTime_month;
        default: return this.runTime_day;
      }
    },
    downtimeData() {
      switch (this.runtimeCycle) {
        case 'day': return this.smallDownNum_day;
        case 'week': return this.smallDownNum_week;
        case 'month': return this.smallDownNum_month;
        default: return this.smallDownNum_day;
      }
    },
    alertTrendData() {
      switch (this.alertCycle) {
        case 'day':
          return this.alertDayData;
        case 'week':
          return this.alertWeekData;
        case 'month':
          return this.alertMonthData;
        default:
          return this.alertDayData;
      }
    }
  },
  mounted() {
    window.addEventListener('resize', this.resizeCharts);
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.resizeCharts);
  },
  methods: {

    exportShutDownData(){
      exportExecl(
        {},
        `/alarm/alarm/dataAnalysis/exportDownData`,
        `小停机明细`,
        'get',
        {
          startTime: moment(this.startTime).format('YYYY-MM-DD'),
          endTime: moment(this.endTime).format('YYYY-MM-DD'),
        }
      )
    },

    changeEquipmentPartName(val) {
      if(!val){
        this.subPartList = []
        return
      }
      getCondition({
        sign: 'SUBPART',
        area: "EXT",
        equipmentName: 'EXTRU03',
        equipmentPartName: val,
      }).then((res) => {
        this.subPartList = res.data.map((item) => {
					return {
						id: item,
						value: dictMap[item][this.lan] || item
					}
				})
      })
    },
    getList() {
      this.fetchMetricsData();
      this.fetchalarmDistributionData();
      this.fetchAlarmTrendData();
      this.getAlarmByFailMode()
      this.fetchAlarmHandCountData();
      this.getMttr()
    },
    // 设备停机分析
    async fetchMetricsData() {
      const response = await listMetrics({
        startTime: this.startTime,
        endTime: this.endTime
      });

      if (response.code === '0000') {
        const data = response.data;
        this.powerOnRate = data.powerOnRate || 0;
        this.smallDownNum = data.smallDownNum || 0;

        this.runTime_day = this.processChartData(data.runTime_day, 'day', true);
        this.runTime_week = this.processChartData(data.runTime_week, 'week', true);
        this.runTime_month = this.processChartData(data.runTime_month, 'month', true);

        this.smallDownNum_day = this.processChartData(data.smallDownNum_day, 'day', false);
        this.smallDownNum_week = this.processChartData(data.smallDownNum_week, 'week', false);
        this.smallDownNum_month = this.processChartData(data.smallDownNum_month, 'month', false);
      }
    },

    handleIndicatorClick(index){
      this.barColor = '#004EA8'
      let level = ''
      if(index === 2){
        level = '1'
        this.barColor = '#F68621'
      }
      if(index === 3){
        this.barColor = '#DC362E'
        level = '2'
      }
      if(level === this.level){
        this.barColor = '#004EA8'
        this.level = ''
      }else{
        this.level = level
      }
      this.fetchAlarmTrendData()
    },

    //  报警故障趋势分析
    async fetchAlarmTrendData() {
      try {
        let param = {
          startTime: this.startTime,
          endTime: this.endTime,
          eName: this.eName,
          subPartName:this.subPartName,
        }  
        if(this.level){
          param.level = this.level
        }
        const response = await getAlarmTrend(param);

        if (response.code === '0000') {
          // 根据周期类型处理不同数据
          switch (this.alertCycle) {
            case 'day':
              this.alertDayData = this.processTrendData(response.data.countDay, 'day');
              break;
            case 'week':
              this.alertWeekData = this.processTrendData(response.data.countWeek, 'week');
              break;
            case 'month':
              this.alertMonthData = this.processTrendData(response.data.countMonth, 'month');
              break;
          }
          // 更新 indicatorList 的数据
          this.indicatorList = [
            {
              type: '报警总数',
              value: response.data.total || 0,
              compare: response.data.allTotal === 0? 0:(response.data.total / response.data.allTotal * 100).toFixed(2),
              progress: response.data.total / response.data.allTotal * 100,
              allTotal: response.data.allTotal
            },
            {
              type: '日均报警',
              value: response.data.avgTotal || 0, 
              compare: '', 
              progress: 100
            },
            {
              type: '一般报警总数',
              value: response.data.averagetTotal || 0,
              compare: response.data.allTotal===0?0:(response.data.averagetTotal / response.data.allTotal * 100).toFixed(2),
              progress: response.data.averagetTotal / response.data.allTotal * 100,
              allTotal: response.data.allTotal
            },
            {
              type: '严重报警总数',
              value: response.data.seriousTotal || 0, 
              compare: response.data.allTotal===0? 0:(response.data.seriousTotal / response.data.allTotal * 100).toFixed(2),
              progress: response.data.seriousTotal / response.data.allTotal * 100,
              allTotal: response.data.allTotal
            }
          ];
        }
      } catch (error) {
        console.error('获取报警趋势数据失败:', error);
      }
    },

    // 报警按故障模式区分
    getAlarmByFailMode(){
      getAlarmByEname({
        startTime: this.startTime,
        endTime: this.endTime,
        eName: this.eName,
      }).then(res=>{
        this.alarmByFailMode = res.data
      })
    },

    //  报警处置分析
    async fetchAlarmHandCountData() {
      try {
        const response = await getAlarmHandCount({
          startTime: this.startTime,
          endTime: this.endTime,
          eName: this.eName,
          subPartName:this.subPartName1
        });

        if (response.code === '0000') {
          // 处理平均时间数据，取整数
          const countTotal = response.data.countTotal || {};
          this.avgResponseTime = Math.round(countTotal.confirm) || 0;     // 平均响应时间
          this.avgRecoveryTime = Math.round(countTotal.recover) || 0;    // 平均恢复时间
          this.avgCloseTime = Math.round(countTotal.alarmClose) || 0;     // 平均关闭时间

          // 处理排名数据
          this.processRankData(response.data.topList || []);

          console.log('报警处置分析数据加载成功', response.data);
        } else {
          console.error('获取报警处置分析数据失败:', response.msg);
        }
      } catch (error) {
        console.error('获取报警处置分析数据失败:', error);
      }
    },

    // MTTR
    getMttr(){
      mttrAnalyse({
        startTime: this.startTime,
        endTime: this.endTime,
        type: 'rtmc'
      }).then(res=>{
        let xData = []
        let seriesData = []
        // 处理mttr
        if(res.data){
          this.mttrTableData = []
          Object.keys(res.data).forEach(key=>{
            if(key === 'total'){
              xData.push('全部')
            }else{
              xData.push(key)
            }
            
            seriesData.push((res.data[key].avgRecoverySecond/60).toFixed(1))
            this.mttrTableData.push({
              name: key === 'total' ? '全部' : key,
              value: (res.data[key].avgRecoverySecond/60).toFixed(1),
              count: res.data[key].count
            })
          })
        }
        this.mttrData = ({
          xData,
          seriesData
        })
      })
    },

    // 处理排名数据
    processRankData(topList) {
      // 按 c_total 降序排序
      const sortedData = topList.sort((a, b) => b.c_total - a.c_total);

      // 提取前5名（或其他适当数量）
      const top5Data = sortedData.slice(0, 15);

      // 转换为 RankChart 需要的格式
      this.alertRankData = {
        ids: top5Data.map(item => item.alarmLogId), // 添加报警ID数组
        date: top5Data.map(item => item.createTime), 
        yAxisData: top5Data.map(item => item.name), // 使用报警名称作为Y轴标签
        series: [
          {
            step: 1,
            name: '报警确认',
            type: 'bar',
            stack: 'total',
            emphasis: { focus: 'series' },
            data: top5Data.map(item => item.c2 ? item.c2 / 60 : 0), // c2: 报警确认
            itemStyle: { color: '#004EA8' }
          },
          {
            step: 2,
            name: '报警恢复',
            type: 'bar',
            stack: 'total',
            emphasis: { focus: 'series' },
            data: top5Data.map(item => item.c4 ? item.c4 / 60 : 0), // c4: 报警恢复
            itemStyle: { color: '#ADCAEE' }
          },
          {
            step: 3,
            name: '报警关闭',
            type: 'bar',
            stack: 'total',
            emphasis: { focus: 'series' },
            data: top5Data.map(item => item.c5 ? item.c5 / 60 : 0), // c5: 报警关闭
            itemStyle: { color: '#FEDB00' }
          }
        ]
      };
    },
    processTrendData(rawData, type) {
      if (!rawData || !Array.isArray(rawData)) return [];

      let result = rawData.map(item => {
        let label = '';
        let value = item.total || item.value || 0;

        switch (type) {
          case 'day':
            label = item.day ? item.day.substring(5) : ''; // 显示月-日
            break;
          case 'week':
            label = item.week || ''; // 显示周数，如"2025-32"
            break;
          case 'month':
            label = item.month ? item.month.substring(5) : ''; // 显示月份
            break;
        }

        return {
          label: label,
          value: value
        };
      });

       // 如果返回数据全部都是0，则返回空数组
      let allNodata = true
      result.forEach(item=>{
        if(item.value>0){
          allNodata = false
        }
      })
      if(allNodata){
        return [];
      }
      return result;
    },
    processChartData(rawData, type, isRate) {
      if (!rawData || !Array.isArray(rawData)) return [];

      let result = rawData.map(item => {
        let label = '';
        let value = item.value || 0;

        switch (type) {
          case 'day':
            label = item.day ? item.day.substring(5) : '';
            break;
          case 'week':
            label = item.week || '';
            break;
          case 'month':
            label = item.month ? item.month.substring(5) : '';
            break;
        }

        if (isRate) {
          value = value.toFixed(2);
        }

        return {
          label: label,
          value: value
        };
      });

      // 如果返回数据全部都是0，则返回空数组
      let allNodata = true
      result.forEach(item=>{
        if(item.value>0){
          allNodata = false
        }
      })
      if(allNodata){
        return [];
      }
      return result;
    },
    // 报警分布
    async fetchalarmDistributionData() {
      try {
        const response = await alarmDistribution({
          startTime: this.startTime,
          endTime: this.endTime
        });

        if (response.code === '0000') {
          this.alertDistributionData = response.data;
        } else {
          console.error('Failed to fetch alarm distribution:', response.msg);
          this.alertDistributionData = [];
        }
      } catch (error) {
        console.error('Error calling alarm distribution API:', error);
        this.alertDistributionData = [];
      }
    },
    // 处理饼图图例点击事件
    handlePieLegendSelect(eventData) {
      if(eventData.selected === this.eName){
        this.eName = '';
      }else{
        this.eName = eventData.selected;
      }
      this.subPartName = ''
      this.subPartName1 = ''
      this.changeEquipmentPartName(this.eName)
      this.getAlarmByFailMode()
      this.fetchAlarmTrendData(); //选择饼图图例后重新调用报警趋势分析
      this.fetchAlarmHandCountData()//选择饼图图例后重新调用报警处置分析
    },
    changeRuntimeCycle(type) {
      this.runtimeCycle = type;
      this.$nextTick(() => {
        this.resizeCharts();
      });
    },
    changeAlertCycle(type) {
      this.alertCycle = type;
      this.fetchAlarmTrendData(); // 切换时重新获取数据
      this.$nextTick(() => {
        this.resizeCharts();
      });
    },
    resizeCharts() {
      const charts = [
        this.$refs.runtimeChart,
        this.$refs.downtimeChart,
        this.$refs.alertPieChart,
        this.$refs.alertBarChart,
        this.$refs.trendChart,
        this.$refs.rankChart
      ];
      charts.forEach(chart => {
        if (chart && chart.resizeChart) {
          chart.resizeChart();
        }
      });
    }
  }
}
</script>

<style lang="scss" scoped>

.nodata {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;

  h3 {
    padding-top:30px;
    font-size: 14px;
    color: #999;
    
  }
}

/* 您的样式保持不变 */
.dashboard {
  display: flex;
  flex-direction: column;
  height: 100%;
  position: relative;
}

.map-card {
  // min-height: 400px;
  margin-bottom: 16px;
  padding-top: 10px;

  .el-card__body {
    padding: 20px;
    height: calc(100% - 57px);
    display: flex;
    flex-direction: column;
  }
}

.title-container {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;

  .title {
    display: flex;
    align-items: center;
    gap: 8px;
  }
}

.chart-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
  flex: 1;
}

.chart-section {
  display: flex;
  gap: 16px;
  height: 50%;

  .info-item {
    display: flex;
    flex-direction: column;
    justify-content: center;
    align-items: flex-start;
    width: 330px;
    min-width: 330px;
    padding: 15px;
    background: rgba(0, 78, 168, 0.03);
    border-radius: 8px;
    position: relative;
    .export{
      position: absolute;
      display: flex;
      align-items: center;
      top: 20px;
      right: 20px;
      font-size: 14px;
      color: #004ea8;
      cursor: pointer;
    }
  }

  .chart-box {
    flex: 1;
    height: 100%;
    border-radius: 8px;
    background: #fff;
    position: relative;
  }
}

.info-label {
  font-size: 24px;
  color: #666;
  margin-bottom: 0;
  font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
}

.info-value {
  font-size: 32px;
  font-weight: bold;
  margin-top: 10px;
  color: #333333;

  &.nom-t{
    margin-top: 0;
  }

  span {
    font-size: 24px;
    color: #666;
  }
}

.title-icon {
  width: 16px;
  height: 16px;
}

.title-text {
  font-weight: 600;
  font-size: 16px;
  color: #333333;
}

.alert-tabs {
  display: flex;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  overflow: hidden;
  width: 600px;
}

.alert-tab {
  padding: 8px 15px;
  cursor: pointer;
  font-size: 14px;
  color: #999999;
  text-align: center;
  min-width: 60px;
  background: #fff;
  transition: all 0.3s;
  flex: 1;

  &:not(:last-child) {
    border-right: 1px solid #d9d9d9;
  }

  &.active {
    background: #edf4ff;
    font-weight: 600;
    color: #004ea8;
  }
}

.el-card {
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  border: none;
}

.el-card__header {
  padding: 15px 20px;
  border-bottom: none;
  font-weight: bold;
  background-color: #f8f9fa;
  font-size: 16px;
}

/* 报警处置分析卡片专用样式 */
.disposal-container {
  display: flex;
  height: 100%;
  gap: 16px;
}

.card-left {
  flex: 2.5;
  display: flex;
  flex-direction: column;
}

.f1{
  flex: 1 !important;
}

.card-right {
  flex: 7.5;
  display: flex;
  flex-direction: column;
  position: relative;
  .right{
    position: absolute;
    right: 10px;
    top: 10px;
    float: right;
    display: flex;
    margin-right: 10px;
    .item{
      padding-left: 30px;
      text-align: right;
      justify-content: right;
      align-items: end;
      position: relative;
      &::before{
        content: '';
          display: block;
          width: 15px;
          height: 15px;
          border-radius: 3px;
          position: absolute;
          top: 50%;
          left: 10px;
          transform: translateY(-50%);
      }
      &:first-child{
        &::before{
          background: #004EA8;
        } 
      }
      &:nth-child(2){
        &::before{
          background: #ADCAEE;
        } 
      }
      &:nth-child(3){
        &::before{
          background: #FEDB00;
        } 
      }
    }
  }
}

.info-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;

  .info-item {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    // height: 100px;
    padding: 8px 24px;
    background: rgba(0, 78, 168, 0.03);
    border-radius: 8px;

    .info-label {
      font-size: 20px;
      color: 666;
      margin-bottom: 0;
    }

    .info-value {
      font-size: 32px;
      font-weight: bold;
      color: #333333;

      span {
        font-size: 20px;
        color: #666;
      }
    }
  }
}

.card-right .chart-container {
  flex: 1;
  display: flex;

  .chart-box {
    flex: 1;
    border-radius: 8px;
    background: #fff;
  }
}

@media (max-width: 768px) {
  .disposal-container {
    flex-direction: column;
  }

  .card-left,
  .card-right {
    flex: none;
    width: 100%;
  }
}

.type-list {
  width: 100%;
  height: calc(100% - 20px);
  display: flex;
  flex-direction: row;
  justify-content: space-between;

  .type-item {
    width: 24%;
    height: 130px;
    background: rgba(0, 78, 168, 0.03);
    border-radius: 8px 8px 8px 8px;
    &.active{
      background: rgba(125, 185, 234, 0.593);
    }

    .item-type {
      font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
      font-weight: 500;
      font-size: 18px;
      color: #666666;
      margin: 5% 0 0 5%;
    }

    .item-value {
      font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
      font-weight: 600;
      font-size: 32px;
      color: #333333;
      margin: 5% 0 0 5%;
    }

    .item-compare {
      font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
      font-weight: 500;
      font-size: 16px;
      margin: 5% 0 0 5%;
      display: flex;
      align-items: center;
    }
  }
}
</style>