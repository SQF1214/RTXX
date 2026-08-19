<template>
  <div class="rtem-container">
    <el-card>
      <div class="indicator-card">
        <div class="title">
          <img class="title-icon" src="@/assets/images/title-icon.png" alt="" />
          <div class="title-text">报警分布分析</div>
        </div>
        <div class="indicator-area">
          <PieChart
            style="width: 50%;height:400px"
            title="RTMC"
            theme="blue"
            :data="pieChartData"
            @legend-click="legendClick"
          />
          <div class="type-list">
            <div
              class="type-item"
              v-for="(item, index) in indicatorList"
              :key="item.type"
            >
              <div class="item-type">{{ item.type }}</div>
              <div
                style="display: flex;flex-direction: row; justify-content: space-between; align-items: center; width: 90%;"
              >
                <div class="item-value">
                  {{ item.value }}
                  <span
                    class="total"
                    v-if="item.total && item.type !== '日均报警'"
                  >
                    &nbsp; /{{ item.total }}
                  </span>
                </div>
                <div
                  class="item-compare"
                  v-if="item.total && item.type !== '日均报警'"
                >
                  {{ Math.abs((item.value / item.total) * 100).toFixed(1) }}%
                </div>
              </div>

              <el-progress
                :percentage="
                item?.total === 0 ? 0 :
                  Number(Math.abs((item.value / item.total) * 100).toFixed(1))
                "
                :stroke-width="20"
                :show-text="false"
                :color="progressColor(index)"
                style="margin:10px 25px 0;"
              />
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <el-card class="analysis-card">
      <div class="tab-card">
        <div class="date-tab tab-wrapper">
          <div class="alert-tabs">
            <div
              class="alert-tab"
              :class="{ active: runtimeCycle === '1' }"
              @click="changeCycleType('1')"
            >
              日
            </div>
            <div
              class="alert-tab"
              :class="{ active: runtimeCycle === '2' }"
              @click="changeCycleType('2')"
            >
              周
            </div>
            <div
              class="alert-tab"
              :class="{ active: runtimeCycle === '3' }"
              @click="changeCycleType('3')"
            >
              月
            </div>
          </div>
        </div>
      </div>
      <div class="analysis-area">
        <div class="chart-box">
          <div class="title">
            <img
              class="title-icon"
              src="@/assets/images/title-icon.png"
              alt=""
            />
            <div class="title-text">SKU能耗报警分析</div>
          </div>
          <TrendChart
            ref="TrendChart"
            :chart-data="alertTrendData"
            :auto-resize="true"
            v-if="alertTrendData?.xData?.length > 0"
          />
          <div v-else class="nodata">
            <h3>无数据</h3>
          </div>
        </div>
        <div class="progress">
          <div class="title">
            <img
              class="title-icon"
              src="@/assets/images/title-icon.png"
              alt=""
            />
            <div class="title-text">SKU能耗报警排名</div>
          </div>
          <template v-if="progressList.length > 0">
            <div
              class="progress-box flex"
              v-for="(item, index) in progressList"
              :key="index"
              :class="{ active: item.name === currentSku }"
              @click="selectSku(item)"
            >
              <div class="iconWrap flex-center">
                {{ index + 1 }}
              </div>
              <div class="content">
                <div class="info">
                  <div class="main-info">
                    <span class="name">{{ item.name }}</span>
                    <span class="value">{{ item.value }}</span>
                  </div>
                </div>
                <div class="progressContent">
                  <el-progress
                    :percentage="item?.progress?Number(item.progress) : 0"
                    :show-text="false"
                    color="#004EA8"
                    :stroke-width="15"
                  ></el-progress>
                </div>
              </div>
            </div>
          </template>
       
          <div v-else class="nodata">
            <h3>无数据</h3>
          </div>
        </div>
      </div>
    </el-card>
    <TableChart :timeRange="timeRange" :sku="currentSku" />
  </div>
</template>

<script>
import RuntimeChart from './components/RuntimeChart.vue'
import PieChart from './components/PieChartNew.vue'
import TrendChart from './components/TrendChartNew.vue'
import RankChart from './components/RankChart.vue'
import TableChart from './components/TableChart.vue'
import moment from 'moment'
import {
  getAlarmCount,
  getSkuEnergyCount
} from '@/api/analyse'

export default {
  props: {
    timeRange: {
      type: [],
      default: () => [],
    },
  },
  components: {
    RuntimeChart,
    PieChart,
    TrendChart,
    RankChart,
    TableChart,
  },
  data() {
    return {
      runtimeCycle: '1', // 选择的周期类型
      allAlertCount: 0, // 报警总数
      dangerAlertCount: 0, // 严重报警总数
      normalAlertCount: 0, // 一般报警总数

      indicatorList: [
        {
          type: '报警总数',
          value: 0,
          total: 0,
        },
        {
          type: '日均报警',
          value: 0,
          total: 0,
        },
        {
          type: '严重报警总数',
          value: 0,
          total: 0,
        },
        {
          type: '一般报警总数',
          value: 58.0,
          total: 0,
        },
      ],
      alertData: [],
      progressColors: ['#004EA8', '#ADCAEE', '#DC362E', '#F68621'],
      progressList: [],
      pieChartData: [],
      alertTrendData: { xData: [], seriesData: [] },
      currentName: '',
      dayCount: 0,
      currentSku: null
    }
  },
  
  watch: {
    timeRange: {
      handler(newVal) {
        this.calculateDayCount(newVal)
        this.fetchData()
      },
      deep: true,
      immediate: true,
    },
  },
  methods: {

    selectSku(item){
      if(item.name == this.currentSku){
        this.currentSku = null
        return
      }
      this.currentSku = item.name
    },

    calculateDayCount(range) {
      if (!range || range.length < 2) {
        this.dayCount = 0
        return
      }

      const [startTime, endTime] = range
      if (!startTime || !endTime) {
        this.dayCount = 0
        return
      }

      this.startTime = startTime
      // this.endTime = endTime

      // this.startTime = moment(startTime).format('YYYY-MM-DD')
      this.endTime = moment(endTime).add(1, 'days').format('YYYY-MM-DD')

      const start = new Date(startTime)
      const end = new Date(endTime)

      if (isNaN(start.getTime()) || isNaN(end.getTime())) {
        // 非法日期
        this.dayCount = 0
        return
      }

      const diffTime = end - start
      this.dayCount = Math.floor(diffTime / (1000 * 60 * 60 * 24)) + 1
    },

    fetchData() {
      this.fetchAlarmCount()
      this.fetchSkuEnergyCount()
      this.fetchSkuEnergyRank()
    },
    progressColor(index) {
      // 前四个固定颜色，其他用默认颜色
      return this.progressColors[index] || '#004EA8'
    },
    changeCycleType(type) {
      if (this.runtimeCycle === type) {
        return
      }
      this.runtimeCycle = type
      this.fetchSkuEnergyCount()
    },
    fetchAlarmCount() {
      getAlarmCount({
        startTime: this.startTime,
        endTime: this.endTime,
      }).then((response) => {
        const rtemCount = response.data.rtemCount || []

        // pieChartData
        this.pieChartData = rtemCount.map((item) => ({
          name: item.alarmTypeName,
          value: item.num,
        }))
        this.pieChartData.sort((a, b) => b.value - a.value)

        // 总报警数
        this.allAlertCount = response.data.total || 0

        // 严重报警数（seriousNum 总和）
        this.dangerAlertCount = rtemCount.reduce(
          (sum, item) => sum + (item.seriousNum || 0),
          0
        )

        // 一般报警数（generalNum 总和）
        this.normalAlertCount = rtemCount.reduce(
          (sum, item) => sum + (item.generalNum || 0),
          0
        )

        // 更新 indicatorList
        if (this.indicatorList && this.indicatorList.length > 0) {
          this.indicatorList[0].value = this.allAlertCount
          this.indicatorList[0].total = this.allAlertCount
          this.indicatorList[1].value = Math.abs(
            this.allAlertCount / this.dayCount
          ).toFixed(1)

          this.indicatorList[1].total = Math.abs(
            this.allAlertCount / this.dayCount
          ).toFixed(1)
          this.indicatorList[2].value = this.dangerAlertCount
          this.indicatorList[2].total = this.dangerAlertCount
          this.indicatorList[3].value = this.normalAlertCount
          this.indicatorList[3].total = this.normalAlertCount
        }

        // alertData
        this.alertData = rtemCount
      })
    },
    //报警项点击
    legendClick(name) {
      if (this.currentName !== name) {
        this.currentName = name
        if (name) {
          this.alertData.forEach((v) => {
            if (name === v.alarmTypeName) {
              this.indicatorList[0].value = v.num
              this.indicatorList[1].value = this.indicatorList[1].value = Math.abs(
                v.num / this.dayCount
              ).toFixed(1)
              this.indicatorList[1].total = this.indicatorList[1].value = Math.abs(
                v.num / this.dayCount
              ).toFixed(1)
              this.indicatorList[2].value = v.seriousNum
              this.indicatorList[3].value = v.generalNum
            }
          })
        }
      } else {
        this.currentName = name
        this.indicatorList[0].value = this.allAlertCount
        this.indicatorList[0].total = this.allAlertCount
        this.indicatorList[1].value = Math.abs(
          this.allAlertCount / this.dayCount
        ).toFixed(1)

        this.indicatorList[1].total = Math.abs(
          this.allAlertCount / this.dayCount
        ).toFixed(1)
        this.indicatorList[2].value = this.dangerAlertCount
        this.indicatorList[2].total = this.dangerAlertCount
        this.indicatorList[3].value = this.normalAlertCount
        this.indicatorList[3].total = this.normalAlertCount
      }
    },
    // 获取SKU能耗报警分析数据
    fetchSkuEnergyCount() {
      getSkuEnergyCount({
        startTime: this.startTime,
        endTime: this.endTime,
        type: this.runtimeCycle, // 1-日 2-周 3-月
      }).then((response) => {
        const countData = response.data.countData || {}
        // 转成数组
        const xData = Object.keys(countData).map((dateStr) => {
          // 如果是日期格式 YYYY-MM-DD，就截取 MM-DD
          const match = dateStr.match(/\d{4}-(\d{2}-\d{2})/)
          return match ? match[1] : dateStr
        })

        const seriesData = Object.values(countData)

        // 给柱图赋值
        this.alertTrendData = {
          xData,
          seriesData,
        }
      })
    },
    // 获取SKU能耗报警排名
    fetchSkuEnergyRank() {
      getSkuEnergyCount({
        startTime: this.startTime,
        endTime: this.endTime,
        type: 4, // Top5排名
      }).then((response) => {
        const skuCount = response.data.skuCount || {}

        // 转成数组
        const list = Object.entries(skuCount).map(([name, value]) => ({
          name,
          value,
        }))

        // 找最大值，用于计算百分比
        const maxValue = Math.max(...list.map((item) => item.value))

        // 加上 progress
        this.progressList = list.map((item) => ({
          ...item,
          progress:
            maxValue > 0 ? ((item.value / maxValue) * 100).toFixed(1) : 0,
        }))
      })
    },
  },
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
.indicator-card {
  padding: 10px;
  height: 400px;
  .indicator-area {
    width: 100%;
    height: 100%;
    display: flex;
    flex-direction: row;
  }
  .type-list {
    width: 50%;
    height: calc(100% - 20px);
    display: flex;
    flex-direction: row;
    flex-wrap: wrap;
    justify-content: space-between;
    .type-item {
      width: 48%;
      height: 160px;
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
      .total {
        font-weight: 400;
        font-size: 24px;
        color: #666666;
      }
      .item-compare {
        font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
        font-weight: 400;
        font-size: 24px;
        color: #666666;
        margin: 5% 0 0 5%;
        display: flex;
        align-items: center;
      }
    }
  }
}
.el-card {
  border-radius: 8px;
}
.center-area {
  margin-top: 20px;
  width: 100%;
  height: 450px;
  display: flex;
  flex-direction: row;
  gap: 20px;
  .activity-card {
    padding: 10px;
    flex: 1;
    border-radius: 8px;
    height: 100%;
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
      }
    }
  }
  .user-card {
    padding: 10px;
    flex: 1;
    border-radius: 8px;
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
  margin-top: 10px;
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
.analysis-card {
  padding: 10px;
  width: 100%;
  position: relative;
}
.analysis-area {
  width: 100%;
  height: 530px;

  display: flex;
  flex-direction: row;
  .chart-box {
    width: 65%;
    height: 500px;
  }
}
.tab-card {
  width: 50%;
  display: flex;
  flex-direction: row;
  position: absolute;
  top: 10px;
  left: 15%;
}
.tab-wrapper {
  width: 100%;
  margin-right: 20px;
}
.type-tab {
  width: 15%;
}

.alert-tabs {
  display: flex;
  border: 1px solid #d9d9d9;
  margin: 11px 0;
  border-radius: 8px;
  overflow: hidden; // 防止圆角内溢出
  float: right;
  width: 300px;
}

.alert-tab {
  z-index: 9999;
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
.progress {
  flex: 1;
  justify-content: center;
  align-items: center;
  margin-left: 20px;
  .title {
    margin-bottom: 20px;
  }
  h3 {
    font-family: 14px;
    color: #999999;
    margin: 63px auto;
    text-align: center;
  }
  .progress-box {
    // height: 80px;
    cursor: pointer;
    background: rgba(0, 78, 168, 0.03);
    border-radius: 8px 8px 8px 8px;
    padding: 16px 0;
    margin-bottom: 20px;
    &.active{
      background: rgba(125, 185, 234, 0.593);
    }
    .iconWrap {
      color: #fff;
    }
  }
  .iconWrap {
    flex-basis: 20px;
    height: 20px;
    background: #004ea8;
    border-radius: 0px 4px 4px 0px;
    margin-right: 20px;
  }
  .content {
    flex: 1;

    .main-info {
      display: inline-block;
      // margin: 10px 0;
      .label {
        font-weight: 400;
        font-size: 12px;

        white-space: nowrap; /* 防止文字换行 */
        margin-right: 5px;
      }
      .name {
        font-weight: 500;
        font-size: 14px;
        font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
        color: #666666;
        flex: 1;
      }
      .value {
        margin-left: 20px;
        font-weight: bold;
        font-size: 16px;
        color: #333333;
        font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
        flex: 1;
      }
    }
    .val {
      .value {
        font-weight: bold;
        font-size: 20px;
        color: #004ea8;
      }
    }

    .progressContent {
      width: 95%;
      margin-top: 10px;
    }
  }
}
</style>
