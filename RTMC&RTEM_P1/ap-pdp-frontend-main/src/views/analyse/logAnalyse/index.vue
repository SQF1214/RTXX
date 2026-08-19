<template>
  <div class="activity-container">
    <el-card>
      <div class="tab-card">
        <div class="tab-wrapper type-tab">
          <div class="alert-tabs">
            <div
              class="alert-tab"
              :class="{ active: roleType === 'RTMC' }"
              @click="changeRoleType('RTMC')"
            >
              RTMC
            </div>
            <div
              class="alert-tab"
              :class="{ active: roleType === 'RTEM' }"
              @click="changeRoleType('RTEM')"
            >
              RTEM
            </div>
          </div>
        </div>
        <div class="date-tab tab-wrapper">
          <div class="alert-tabs">
            <div
              class="alert-tab"
              :class="{ active: cycle === 'day' }"
              @click="changeCycleType('day')"
            >
              今天
            </div>
            <div
              class="alert-tab"
              :class="{ active: cycle === 'last' }"
              @click="changeCycleType('last')"
            >
              昨天
            </div>
            <div
              class="alert-tab"
              :class="{ active: cycle === '7' }"
              @click="changeCycleType('7')"
            >
              过去7天
            </div>
            <div
              class="alert-tab"
              :class="{ active: cycle === '30' }"
              @click="changeCycleType('30')"
            >
              过去30天
            </div>
          </div>
        </div>
        <el-form ref="form" :inline="true">
          <el-form-item label="时间">
            <el-date-picker
              v-model="time"
              type="daterange"
              value-format="yyyy-MM-dd"
              format="yyyy-MM-dd"
              unlink-panels
              range-separator="至"
              @change="initAll"
            />
          </el-form-item>
        </el-form>
      </div>
    </el-card>

    <el-card>
      <div class="indicator-card">
        <div class="title">
          <img class="title-icon" src="@/assets/images/title-icon.png" alt="" />
          <div class="title-text">关键指标</div>
        </div>
        <div class="type-list">
          <div class="type-item" v-for="(item, index) in indicatorList" :key="item.type">
            <div class="item-type">{{ item.type }}</div>
            <div
              style="display: flex;flex-direction: row; justify-content: space-between; align-items: center; width: 90%;"
            >
              <div class="item-value">{{ item.value }}{{ item.unit }}</div>
              <div
                class="item-compare"
                v-if="item.compare"
                :style="{ color: item.compare==0 ? '#000' : item.compare >= 0 ? '#8DC63F' : '#DC362E' }"
              >
                {{ Math.abs(item.compare) }}%

                <img
                  v-if="item.compare > 0"
                  style="width: 15px;margin-left: 10px;"
                  src="@/assets/images/up-icon.png"
                  alt=""
                />
                <img
                  v-if="item.compare < 0"
                  style="width: 15px;margin-left: 10px;"
                  src="@/assets/images/down-icon.png"
                  alt="icon"
                />
              </div>
            </div>

            <el-progress
              :percentage="item.progress"
              :stroke-width="20"
              :show-text="false"
              :color="progressColors[index]"
              style="margin:20px 25px 0;"
            />
          </div>
        </div>
      </div>
    </el-card>

    <div class="center-area">
      <el-card class="activity-card">
        <div class="title">
          <div
            style="display: flex;flex-direction: row; align-items: center; gap: 8px;"
          >
            <img
              class="title-icon"
              src="@/assets/images/title-icon.png"
              alt=""
            />
            <div class="title-text">活跃用户TOP10</div>
          </div>

          <div class="export" @click="exportActData">
            明细导出
            <img src="@/assets/imgs/_export.png" alt="logo"  />
          </div>
        </div>
        <div class="activity-list">
          <div class="activity-item" v-for="(item, index) in activityList">
            <div class="rank">No.{{ index + 1 }}</div>
            <div class="type">{{ item.type }}</div>
            <div class="name">{{ item.name }}</div>
            <el-progress
              :percentage="item.progress"
              :stroke-width="10"
              :show-text="false"
              color="#004EA8"
              style="flex: 1; margin: 0 10px;"
            />
            <div class="total">{{ item.total }}</div>
          </div>
        </div>
      </el-card>

      <el-card class="user-card">
        <div class="title">
          <img class="title-icon" src="@/assets/images/title-icon.png" alt="" />
          <div class="title-text">登录用户分布</div>
        </div>
        <div class="pie-area">
          <PieChart
            style="width: 50%;height:400px"
            title="RTMC"
            theme="blue"
            :data="rtmcData"
          />
          <PieChart
            style="width: 50%;height:400px"
            title="RTEM"
            theme="yellow"
            :data="rtemData"
          />
        </div>
      </el-card>
    </div>

    <el-card>
      <div class="indicator-card">
        <div class="title">
          <img class="title-icon" src="@/assets/images/title-icon.png" alt="" />
          <div class="title-text">访问频次按模块统计</div>
          <div class="export" @click="exportPanelData">
            明细导出
            <img src="@/assets/imgs/_export.png" alt="logo" />
          </div>
        </div>

        <CrossChart
          style="width: 100%; height: 400px"
          :data="panelData"
        />
      </div>
    </el-card>

    <el-card>
      <div class="indicator-card">
        <div class="title">
          <img class="title-icon" src="@/assets/images/title-icon.png" alt="" />
          <div class="title-text">近30日登录次数按域分布</div>
        </div>

        <VerticalChart
          style="width: 100%; height: 400px"
          :chartData="verticalChartData"
        />
      </div>
    </el-card>
  </div>
</template>

<script>
import PieChart from './components/PieChart.vue'
import CrossChart from './components/CrossChart.vue'
import VerticalChart from './components/VerticalChart.vue'
import { exportExecl } from '@/utils/export.js'
import { userActiveLog, avtiveUserTop, loginDistribution, countByPanelTop10, loginDistributionLast30Days } from '@/api/system'
import moment from 'moment'
const defaultData = [{
  name: "SHO",
  value: 0
},{
  name: "RT_Consultant",
  value: 0
},{
  name: "HPT",
  value: 0
},{
  name: "MU",
  value: 0
},{
  name: "Plant",
  value: 0
}]
const defaultRTEMData = [{
  name: "SHO",
  value: 0
},{
  name: "HPT",
  value: 0
},{
  name: "MU",
  value: 0
},{
  name: "Plant",
  value: 0
}]
export default {
  components: {
    PieChart,
    CrossChart,
    VerticalChart,
  },
  data() {
    return {
      typeActive: 'RTMC', // 选择的类型
      cycle: '30', // 选择的周期类型
      roleType: null,
      time: [new Date(new Date().getTime() - 30 * 24 * 60 * 60 * 1000),new Date()],
      rtmcData: [...defaultData],
      rtemData: [...defaultRTEMData],
      panelData: [],
      indicatorList: [
        {
          type: '活跃用户',
          value: 0,
          compare: 0,
          progress: 100,
        },
        {
          type: '登录次数',
          value: 0,
          compare: 0,
          progress: 100,
        },
        {
          type: '登出次数',
          value: 0,
          compare: 0,
          progress: 100,
        },
        {
          type: '使用率',
          value: 0,
          compare: 0,
          progress: 0,
          unit: '%'
        },
      ],
      progressColors: ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C'],
      activityList: [],
      verticalChartData: {},
      moduleName: {
        'currentAlert': '当前报警',
        'historyAlert': '历史报警',
        'ext': '挤出机主页',
        'mix': '密炼机主页',
        'RTMC': '设备分析',
        'RTEM': '能耗分析',
        'analyse': '报警分析',
        'alertConfig': '报警配置',
        'dataConfig': '数据配置',
        'system': '系统管理',
        'noticeConfig': '报警通知配置',
      }
    }
  },

  created(){
    this.initAll()
  },

  methods: {

    exportActData(){
			exportExecl(
        {},
        `/system/log/UserActive/expert/exportActiveUserData`,
        `活跃用户统计`,
        'get',
        {
          roleType: this.roleType,
          startTime: moment(this.time[0]).format('YYYY-MM-DD'),
          endTime: moment(this.time[1]).format('YYYY-MM-DD'),
        }
      )
		},

     exportPanelData(){
			exportExecl(
        {},
        `/system/log/UserActive/expert/exportCountByPanel`,
        `模块访问频次统计`,
        'get',
        {
          roleType: this.roleType,
          startTime: moment(this.time[0]).format('YYYY-MM-DD'),
          endTime: moment(this.time[1]).format('YYYY-MM-DD'),
        }
      )
		},

    initAll(){
      this.getUserActiveLog()
      this.getAvtiveUserTop()
      this.loginDistribution()
      this.getCountByPanelTop10()
      this.getLoginDistributionLast30Days()
    },

    // 获取关键指标
    getUserActiveLog() {
      userActiveLog({
        roleType: this.roleType,
        startTime: moment(this.time[0]).format('YYYY-MM-DD'),
        endTime: moment(this.time[1]).format('YYYY-MM-DD'),
      }).then(res=>{
        this.indicatorList[0].value = res?.data?.activeUser || 0
        this.indicatorList[0].compare = res?.data?.activeUserGrowthRate || 0
        this.indicatorList[1].value = res?.data?.login || 0
        this.indicatorList[1].compare = res?.data?.loginGrowthRate || 0
        this.indicatorList[2].value = res?.data?.loginOut || 0
        this.indicatorList[2].compare = res?.data?.loginOutGrowthRate || 0
        this.indicatorList[3].value = Number(res?.data?.activeUserRate) || 0
        this.indicatorList[3].compare = res?.data?.activeUserRateYOY || 0
        this.indicatorList[3].progress = Number(res?.data?.activeUserRate) || 0
      })
    },

    // 获取登录次数TOP10
    getAvtiveUserTop() {
      avtiveUserTop({
        roleType: this.roleType,
        startTime: moment(this.time[0]).format('YYYY-MM-DD'),
        endTime: moment(this.time[1]).format('YYYY-MM-DD'),
      }).then(res=>{
        this.activityList = []
        let all = 0
        res?.data?.forEach((item, index) => {
          if(index==0){
            all = item?.total * 1.2
          }
          this.activityList.push({
            rank: index + 1,
            type: item?.userType,
            name: item?.userName.includes('@') ? item?.userName.split('@')[0] : item.userName,
            total: item?.total,
            progress: item.total / all * 100
          })
        })
      })
    },

    // 按域统计
    loginDistribution(){
       loginDistribution({
        startTime: moment(this.time[0]).format('YYYY-MM-DD'),
        endTime: moment(this.time[1]).format('YYYY-MM-DD'),
      }).then(res=>{
        this.rtmcData = JSON.parse(JSON.stringify(defaultData))
        this.rtemData = JSON.parse(JSON.stringify(defaultRTEMData))
        if(res?.data?.length > 0){
          res.data.forEach((item, index) => {
            let currentData = this.rtmcData
            if(item.roleName.includes('rtmc')){
              currentData = this.rtmcData
              if(item.roleName.includes('sho')){
                currentData[0].value = item.total
              }
              if(item.roleName.includes('rt_consultant')){
                currentData[1].value = item.total
              }
              if(item.roleName.includes('hpt')){
                currentData[2].value = item.total
              }
              if(item.roleName.includes('mu')){
                currentData[3].value = item.total
              }
              if(item?.roleName.includes('plant')){
                currentData[4].value = item.total
              }
            }
            if(item.roleName.includes('rtem')){
              currentData = this.rtemData
              if(item.roleName.includes('sho')){
                currentData[0].value = item.total
              }
              if(item.roleName.includes('hpt')){
                currentData[1].value = item.total
              }
              if(item.roleName.includes('mu')){
                currentData[2].value = item.total
              }
              if(item?.roleName.includes('plant')){
                currentData[3].value = item.total
              }
            }
          })
        }
      })
    },

    // 获取按模块访问频率top10
    getCountByPanelTop10(){
      countByPanelTop10({
        roleType: this.roleType,
        startTime: moment(this.time[0]).format('YYYY-MM-DD'),
        endTime: moment(this.time[1]).format('YYYY-MM-DD'),
      }).then(res=>{
        if(res?.data?.length > 0){
          this.panelData = []
          res.data.forEach((item, index) => {
            this.panelData.push({
              name: item.panel?this.moduleName[item.panel] : '',
              value: item?.total
            })
          })
        }
      })
    },

    getLoginDistributionLast30Days(){
      loginDistributionLast30Days({
        startTime: moment(this.time[0]).format('YYYY-MM-DD'),
        endTime: moment(this.time[1]).format('YYYY-MM-DD'),
      }).then(res=>{
        this.verticalChartData = this.init30DaysData(res.data)
      })
    },

    init30DaysData(data){
      const dates = []
      const RTMC = []
      const RTEM = []

      data.forEach((item, index) => {
        dates.push(item?.date)
        RTMC.push(item?.rtmcCount)
        RTEM.push(item?.rtemCount)
      })

      return { dates, RTMC, RTEM }
    },

    changeRoleType(type){
      if (this.roleType === type) {
        this.roleType = null
        this.initAll()
        return
      }
      this.roleType = type
      this.initAll()
    },

    changeCycleType(type) {
      if (this.cycle === type) {
        return
      }
      this.cycle = type
      switch(this.cycle){
        case 'day':
          this.time = [new Date(), new Date()]
          this.initAll()
          break
        case 'last':
          this.time = [new Date(new Date().getTime() - 24 * 60 * 60 * 1000), new Date(new Date().getTime() - 24 * 60 * 60 * 1000)]
          this.initAll()
          break
        case '7':
          this.time = [new Date(new Date().getTime() - 7* 24 * 60 * 60 * 1000), new Date()]
          this.initAll()
          break
        case '30':
          this.time = [new Date(new Date().getTime() - 30 * 24 * 60 * 60 * 1000), new Date()]
          this.initAll()
          break
        default:
          break
      }
    },
  },
}
</script>

<style lang="scss" scoped>
::v-deep .el-card {
  margin-bottom: 20px;
}
::v-deep .el-card__body {
  padding: 10px;
}
.activity-container {
  display: flex;
  flex-direction: column;
}
.tab-card {
  display: flex;
  flex-direction: row;
}
.tab-wrapper {
  width: 100%;
  margin-right: 20px;
}
.type-tab {
  width: 15%;
}
.date-tab {
  width: 30%;
}

.alert-tabs {
  display: flex;
  border: 1px solid #d9d9d9;
  margin: 11px 0;
  border-radius: 8px;
  overflow: hidden; // 防止圆角内溢出
}

.alert-tab {
  flex: 1; // 自动均分父容器宽度
  text-align: center;
  padding: 4px 0;
  cursor: pointer;
  font-size: 16px;
  font-weight: 400;
  color: #999;
  line-height: 1.5;
  position: relative;

  & + .alert-tab {
    border-left: 1px solid #d9d9d9;
  }

  &.active {
    background: #edf4ff;
    color: #004ea8;
    font-weight: 600;
  }
}

:deep(.el-form--inline) {
  display: flex;
  align-items: center;
}
.el-form-item {
  margin-bottom: 0;
}
.indicator-card {
  padding: 10px;
  .type-list {
    margin-top: 20px;
    width: 100%;
    height: calc(100% - 20px);
    display: flex;
    flex-direction: row;
    justify-content: space-between;
    .type-item {
      width: 24%;
      padding-bottom: 20px;
      background: rgba(0, 78, 168, 0.03);
      border-radius: 8px 8px 8px 8px;
      .item-type {
        font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
        font-weight: 500;
        font-size: 24px;
        color: #666666;
        margin: 5% 0 0 5%;
      }
      .item-value {
        font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
        font-weight: 600;
        font-size: 40px;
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
}
.center-area {
  // margin: 20px 0 30px;
  margin-bottom: 20px;
  width: 100%;
  height: 450px;
  display: flex;
  flex-direction: row;
  gap: 20px;
  .activity-card {
    height: 450px;
    padding: 10px;
    flex: 1;
    border-radius: 8px;
    .activity-list {
      margin-top: 20px;
      width: 100%;
      height: 400px;
      justify-content: space-between;
      .activity-item {
        width: 100%;
        height: 28px;
        margin-bottom: 10px;
        background: rgba(0, 78, 168, 0.03);
        border-radius: 4px 4px 4px 4px;
        display: flex;
        flex-direction: row;
        align-items: center;
        ::v-deep .el-progress-bar__outer {
          background: #edf4ff;
          border-radius: 4px 4px 4px 4px;
        }
        .type{
          width: 100px;
        }
        .rank {
          height: 50%;
          width: 24px;
          background: #004ea8;
          border-radius: 0px 4px 4px 0px;
          color: #fff;
          font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
          font-weight: 500;
          font-size: 8px;
          margin-right: 20px;
          display: flex;
          align-items: center;
          justify-content: center;
        }
        .name {
          font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
          font-weight: bold;
          font-size: 16px;
          color: #333333;
          margin-right: 20px;
          width: 100px;
          text-align: left;
        }
        .total{
           font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
          font-weight: bold;
          font-size: 16px;
          color: #333333;
          width: 50px;
          text-align: right;
        }
      }
    }
  }
  .user-card {
    height: 450px;
    padding: 10px;
    flex: 1;
    border-radius: 8px;
    .pie-area {
      display: flex;
      flex-direction: row;
    }
  }
}
.title {
  display: flex;
  gap: 8px;
  font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
  font-weight: 600;
  font-size: 16px;
  color: #333333;
  position: relative;
  img {
    width: 16px;
    height: 16px;
  }
  .export {
    position: absolute;
    display: flex;
    align-items: center;
    right: 1%;
    font-size: 14px;
    color: #004ea8;
    cursor: pointer;
  }
}
::v-deep .el-progress-bar__outer {
  background: rgba(217, 217, 217, 0.5);
  border-radius: 4px 4px 4px 4px;
}
::v-deep .el-progress-bar__inner {
  border-radius: 4px;
}
</style>
