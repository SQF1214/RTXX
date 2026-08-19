<template>
  <div>
    <el-card>
      <div class="title-area">
        <div class="title">{{ detail.equipmentName + ' ' }} 设备 {{ ' ' +  (detail.snapshotType== '0' ? '故障' : '自定义')  + ' ' }} 快照详情页面</div>
        <div>
          <el-button type="primary" @click="goBack">返回</el-button>
        </div>
      </div>
    </el-card>
    <el-card>
      <div class="title">
        <img class="title-icon" src="@/assets/images/title-icon.png" alt="" />
        <div class="title-text">基本信息</div>
        <div class="export" @click="exportShutDownData">
          <img src="@/assets/imgs/_export.png" alt="logo" />
          导出
        </div>
      </div>
      <div class="info-area">
        <el-row :gutter="20">
          <el-col :span="8">快照名称：{{ detail.snapshotName }}</el-col>
          <el-col :span="8"
            >快照类型：{{ showSnapshotType(detail.snapshotType) }}</el-col
          >
          <el-col :span="8">设备：{{ detail.equipmentName }}</el-col>
          <el-col :span="8">创建时间：{{ detail.createTime }}</el-col>
          <template v-if="detail.alarmInfo">
            <el-col :span="8">传感器数据触发时间：{{ detail.alarmInfo.createTime }}</el-col>
            <el-col :span="8">系统报警时间：{{ detail.alarmInfo.alarTime }}</el-col>
            <el-col :span="8">报警恢复时间：{{ detail.alarmInfo.recoveryTime }}</el-col>
          </template>
          <el-col :span="8">备注：{{ detail.remark }}</el-col>
        </el-row>
      </div>
    </el-card>
    <el-row :gutter="20" class="main-area">
      <div class="left-tree">
        <el-card class="full-height">
          <div class="tree-area">
            <el-tree
              :data="treeData"
              node-key="id"
              default-expand-all
              :props="{ label: 'label', children: 'children' }"
              @node-click="handleNodeClick"
            />
          </div>
        </el-card>
      </div>

      <div class="right-chart">
        <el-card class="full-height">
          <div class="chart-area">
            <div
              class="chart-item"
              v-for="(item, index) in chartList"
              :key="index"
              :class="{ full: chartList.length === 1 }"
            >
              <h4>
                {{ item.detail.equipmentPartName }} <span v-if="item.detail.dataPointId"> / {{ item.detail.dataPointId }} </span>
              </h4>
              <LineChart
                ref="lineCharts"
                :key="item.detail.id"
                :chartData="
                  item.data.map((d) => ({ name: d.dateTime.slice(5), value: d.value }))
                "
                :style="{ height: chartList.length === 1 ? '600px' : '300px' }"
              />
            </div>
          </div>
        </el-card>
      </div>
    </el-row>
  </div>
</template>

<script>
import {
  queryFaultDetailDataById,
  queryFaultDetailByid
} from '@/api/analyse/index.js'
import { getAlertById } from '@/api/alert/currentAlert'
import { detailConfiguration } from '@/api/alert/alertConfig'
import { getDictList } from '@/api/system'
import { exportZip } from '@/utils/export.js'
import LineChart from '../components/lineChart.vue'
export default {
  data() {
    return {
      currentType: null,
      detail: {},
      faultDetailList: [], // 接口返回的完整列表
      selectedNode: null, // 当前选中的树节点
      snapshotTypeList: []
    }
  },
  components: {
    LineChart,
  },

  created() {
    this.getFaultTypeList()
  },

  mounted() {
    this.fetchFaultDetailByid()
    this.fetchFaultDetailDataById()
  },
  watch: {
    chartData: {
      deep: true,
      handler() {
        this.$nextTick(() => {
          if (this.chart) this.chart.resize()
        })
      },
    },
  },

  computed: {
    treeData() {
      const partMap = {}
      this.faultDetailList.forEach((item, idx) => {
        const { equipmentPartName, sensorId, dataPointId } = item.detail

        if (!partMap[equipmentPartName]) {
          partMap[equipmentPartName] = {
            id: `part-${idx}-${equipmentPartName}`,
            label: equipmentPartName,
            children: [],
          }
        }

        let sensorNode = partMap[equipmentPartName].children.find(
          (s) => s.label === sensorId
        )
        if (!sensorNode) {
          sensorNode = {
            id: `sensor-${idx}-${sensorId}`,
            label: sensorId,
            children: [],
          }
          partMap[equipmentPartName].children.push(sensorNode)
        }

        // dataPoint 去重
        const existDataPoint = sensorNode.children.find(
          (c) => c.label === dataPointId
        )
        if (!existDataPoint) {
          sensorNode.children.push({
            id: `datapoint-${equipmentPartName}-${sensorId}-${dataPointId}`,
            label: dataPointId,
            raw: item, // 保存原始对象，方便点击时取数据
          })
        }
      })

      return Object.values(partMap)
    },

    chartList() {
      if (this.selectedNode && this.selectedNode.raw) {
        return [this.selectedNode.raw]
      }
      // 默认返回去重后的数据
      const map = new Map()

      // 特殊处理差值, 遍历两个数组求差
      if(this.currentType === '021'){
        const data1 = this.faultDetailList[0].data
        const data2 = this.faultDetailList[1].data
        let diffArr = []
        data1.forEach(item1=>{
          const item2 = data2.find(d=>d.dateTime === item1.dateTime)
          if(item2){
            diffArr.push({
              dateTime: item1.dateTime,
              value: Math.abs((item1.value - item2.value).toFixed(2))
            })
          }
        })

        map.set('差值', {
          detail: {
            equipmentPartName: '差值',
            dataPointId: '',
          },
          data: diffArr
        })
      }

      this.faultDetailList.forEach((item) => {
        const key = item.detail.dataPointId
        if (!map.has(key)) map.set(key, item)
      })
      
      return Array.from(map.values())
    },
  },

  methods: {

    getFaultTypeList(){
      getDictList({type:'fault_snapshot', current: 1, size: -1}).then(res=>{
        this.snapshotTypeList = res.data.records.map(item=>({
          id: item.value,
          value: item.name
        }))
      })
    },

    showSnapshotType(type) {
      if(type == 0){
        return '故障快照'
      }else{
        return '设备快照'
      }
    },

    handleNodeClick(node) {
      this.selectedNode = node
      this.$nextTick(() => {
        this.$refs.lineCharts?.forEach(
          (c) => c.handleResize && c.handleResize()
        )
      })
    },

    goBack() {
      this.$router.push({ path: '/analyse/faultSnapshot' })
    },
    fetchFaultDetailByid() {
      queryFaultDetailByid(this.$route.query.id).then((res) => {
        if (res.code === '0000' && res.data) {
          this.detail = res.data
          if(this.detail?.alarmLogId){
            // 获取报警信息
            getAlertById({alarmLogId: this.detail.alarmLogId}).then(resp=>{
              if(resp.code === '0000' && resp.data){
                this.detail.alarmInfo = resp.data
                this.$forceUpdate()
                this.fetchAlarmConfInfo(this.detail.alarmInfo.alarmConId)
              }
            })
          }
        }
      })
    },

    fetchAlarmConfInfo(alarmConId){
      detailConfiguration(alarmConId).then((res) => {
				this.currentType = res.data.type
			})
    },

    fetchFaultDetailDataById() {
      queryFaultDetailDataById(this.$route.query.id).then((res) => {
        if (res.code === '0000' && res.data) {
          this.faultDetailList = res.data
        }
      })
    },
    exportShutDownData() {
      exportZip(
        {},
        `/device/faultSnapshot/exportMultipleCsv/${this.$route.query.id}`,
        '快照数据',
        'get'
      )
    },
  },
}
</script>

<style lang="scss" scoped>
.title-area {
  width: 100%;
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  align-items: center;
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
}
.form-area {
  margin-top: 16px;
}
.table {
  margin-top: 20px;
}
.info-area {
  background-color: #f7fafc;
  padding: 16px 20px;
  border-radius: 6px;
  margin-top: 20px;

  .el-col {
    padding: 4px 0;
    font-size: 14px;
    color: #333;
  }
}
.chart-area {
  height: 100%;
  width: 100%;
  display: flex;
  flex-direction: row;
  flex-wrap: wrap;
  gap: 20px;
  overflow-y: auto;
}

.chart-item {
  width: 100%;

  background: #f7fafc;
  padding: 12px;
  border-radius: 8px;
}

.chart-item.full {
  flex: 1 1 100%;
}
.export {
  position: absolute;
  display: flex;
  align-items: center;
  right: 20px;
  font-size: 14px;
  color: #004ea8;
  cursor: pointer;
}
.main-area {
  display: flex;
  gap: 20px;
  align-items: stretch;
}

.left-tree {
  width: 400px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
}

.right-chart {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.full-height {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.tree-area {
  flex: 1;
  overflow-y: auto;
}
</style>
