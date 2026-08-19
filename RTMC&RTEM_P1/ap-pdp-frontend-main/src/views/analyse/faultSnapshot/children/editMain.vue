<template>
  <div>
    <el-card>
      <div class="title-area">
        <div class="title">{{ title }}</div>
        <div>
          <el-button type="primary" @click="saveChange('form')">保存</el-button>
          <el-button type="primary" @click="goBack">返回</el-button>
        </div>
      </div>
    </el-card>

    <el-card>
      <div class="title">
        <img class="title-icon" src="@/assets/images/title-icon.png" alt="" />
        <div class="title-text">基本信息</div>
      </div>

      <div class="form-area">
        <!-- 表单区域 -->
        <el-form ref="form" :model="form" label-width="20px" :rules="rules">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label=" " prop="snapshotName">
                <el-input
                  v-model="form.snapshotName"
                  placeholder="请输入快照名称"
                  style="width: 100%;"
                >
                </el-input>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label=" "  prop="equipmentName">
                <el-select
                  v-model="form.equipmentName"
                  placeholder="请选择设备"
                  style="width: 100%;"
                >
                  <el-option label="EXTRU03" value="EXTRU03" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="10">
              <el-form-item label=" "  prop="dateRange">
                <el-date-picker
                  type="datetimerange"
                  v-model="form.dateRange"
                  placeholder="选择开始时间"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  format="yyyy-MM-dd HH:mm:ss"
                  value-format="yyyy-MM-dd HH:mm:ss"
                  style="width: 100%;"
                  @change="chooseTime"
                />
              </el-form-item>

            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="14">
              <el-form-item>
                <el-input v-model="form.remark" placeholder="请输入备注说明" />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>
    </el-card>
    <el-card>
      <div class="form-row">
        <el-button type="primary" icon="el-icon-plus" @click="addRow"
          >新建</el-button
        >
      </div>
      <div class="table">
        <el-row>
          <el-col :span="24">
            <el-table v-loading="loading" :data="tableData">
              <el-table-column type="index" label="序号" />
              <el-table-column prop="equipmentPartName" label="部件">
                <template slot-scope="scope">
                  <span>{{ getName(scope.row.equipmentPartName)}}</span>
                </template>
              </el-table-column> 
              <el-table-column prop="subPartName" label="子部件">
                <template slot-scope="scope">
                  <span>{{ getName(scope.row.subPartName)}}</span>
                </template>
              </el-table-column> 
              <el-table-column prop="sensorId" label="传感器" />
              <el-table-column prop="dataPointId" label="采集项" />
              <el-table-column label="操作">
                <template slot-scope="scope">
                  <el-popconfirm
                    title="确认要删除这条记录吗？"
                    confirm-button-text="确定"
                    cancel-button-text="取消"
                    @confirm="deleteItem(scope.row)"
                  >
                    <el-button type="text" slot="reference">删除</el-button>
                  </el-popconfirm>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination
              background
              :current-page.sync="currentPage"
              layout="total, prev, pager, next"
              :total="total"
              :page-size="pageSize"
              @size-change="handleSizeChange"
              @current-change="handleCurrentChange"
            />
          </el-col>
        </el-row>
      </div>
    </el-card>
    <el-dialog
      :visible.sync="dialogVisible"
      width="900px"
      :show-close="false"
      :close-on-click-modal="false"
      class="alert-dialog"
    >
      <template slot="title">
        <div class="title">
          <img class="title-icon" src="@/assets/images/title-icon.png" alt="" />
          <div class="title-text">新增快照采集项</div>
        </div>
      </template>

      <el-form ref="dialogForm" :model="dialogForm" :inline="true">
        <el-form-item label="部件">
          <el-select
            style="width:150px"
            v-model="dialogForm.equipmentPartName"
            placeholder="请选择部件名称"
            @change="changeEquipmentPartName"
          >
            <el-option
              v-for="item in equipmentPartNameOptions"
              :key="item.id"
              :label="item.value"
              :value="item.id"
            >
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="子部件">
          <el-select
            style="width:150px"
            :disabled="!dialogForm.equipmentPartName"
            v-model="dialogForm.subPartName"
            placeholder="请选择子部件名称"
            @change="changeSubPartName"
          >
            <el-option
              v-for="item in subPartNameOptins"
              :key="item.id"
              :label="item.value"
              :value="item.id"
            >
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="传感器">
          <el-select
            style="width:150px"
            :disabled="!dialogForm.subPartName"
            v-model="dialogForm.sensorId"
            placeholder="请选择传感器名称"
            @change="sensorChange"
          >
            <el-option
              v-for="item in sensorNameOptins"
              :key="item.id"
              :label="item.value"
              :value="item.id"
            >
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="采集点">
          <el-select
            style="width:150px"
            :disabled="!dialogForm.sensorId"
            v-model="dialogForm.dataPointId"
            placeholder="请选择采集点名称"
            @change="dataPointChange"
          >
            <el-option
              v-for="item in dataPointIdOptins"
              :key="item.id"
              :label="item.value"
              :value="item.id"
            >
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <div class="chart-area" v-loading="chartLoading">
        <LineChart :chartData="chartData" width="600px" height="400px" />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">关闭</el-button>
          <el-button type="primary" @click="saveRow">
            确定
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import {
  faultSnapshotAdd,
  esDataById,
  faultSnapshotSync,
  queryFaultDetailByid,
  queryFaultDetailDataById,
  updateSnapshot,
  faultSnapshotDetailsDel,
} from '@/api/analyse/index.js'
import { getSensorList, getdataPointList } from '@/api/config/dataConfig'
import dictMap from '@/assets/lang/dict.js'
import {
  getCount,
  getCondition,
  getAlarmList as getApi,
} from '@/api/alert/currentAlert'
import { getDictList } from '@/api/system'
import LineChart from '../components/lineChart.vue'
import { mapGetters } from 'vuex'

export default {
  data() {
    return {
      title: '新增自定义快照',
      mode: 'add', // add / edit
      dialogVisible: false,
      equipmentPartNameOptions: [], // 部件下拉
      subPartNameOptins: [], // 子部件下拉
      sensorNameOptins: [], // 传感器下拉
      dataPointIdOptins: [
        {
          id: 'P-E-3-TE-Pressure', // 临时测试
          value: 'P-E-3-TE-Pressure',
        },
      ], // 采集点下拉
      form: {
        id: '',
        area: '', // 备注说明
        equipmentName: '', // 设备名称
        partName: '', // 部件名称
        snapshotType: '1', //  手动新增固定自定义快照
        snapshotName: '', // 快照名称
        remark: '',
        dateRange: []
      },

      rules: {
        equipmentName: [
          { required: true, message: '请选择设备名称', trigger: 'change' },
        ],
        partName: [
          { required: true, message: '请选择部件名称', trigger: 'change' },
        ],
        snapshotType: [
          { required: true, message: '请选择快照类型', trigger: 'change' },
        ],
        snapshotName: [
          { required: true, message: '请输入快照名称', trigger: 'blur' },
        ],
        dateRange: [
          { required: true, message: '请选择起止时间', trigger: 'change' },
        ]
      },

      dialogForm: {
        id: '',
        equipmentPartName: '', // 部件名称
        subPartName: '', // 子部件
        sensorId: '', // 传感器
        dataPointId: '', // 采集点id
      },
      loading: false,
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      chartData: [],
      details: [],
      chartLoading: false,
      snapshotTypeList: []
    }
  },
  components: {
    LineChart,
  },

  computed: {
		...mapGetters(['lan']),
	},

  created(){
    this.getFaultTypeList()
  },

  mounted() {
    this.initPage()
    this.changeEquipmentName()
  },

  methods: {

    getName(item){
      return dictMap[item] ? dictMap[item][this.lan] || item : item
    },

    chooseTime(){
      if (this.form.dateRange[0] && this.form.dateRange[1]) {
        const minDate = new Date(this.form.dateRange[0]);
        const maxDate = new Date(this.form.dateRange[1]);
        const diff = (maxDate.getTime() - minDate.getTime()) / 1000 / 60 / 60; // 计算时间差（小时）
        if (diff > 1) {
          this.$message.warning('选择的时间范围不能超过一小时！');
          // 如果时间差超过一小时，重置为最多一小时的时间范围
          this.form.dateRange = [minDate, new Date(minDate.getTime() + 3600000)]; // 加3600000毫秒（1小时）
        }
      }
    },

    getFaultTypeList(){
      getDictList({type:'fault_snapshot', current: 1, size: -1}).then(res=>{
         this.snapshotTypeList = res.data.records.map(item=>({
          id: item.value,
          value: item.name
        }))
      })
    },

    async initPage() {
      const { type, id } = this.$route.query
      this.mode = type || 'add'
      if (this.mode === 'edit') {
        this.title = '编辑自定义快照'
        await this.fetchDetail(id)
        await this.fetchDetailTable(id)
      } else {
        this.title = '新增自定义快照'
      }
    },
    async fetchDetail(id) {
      const res = await queryFaultDetailByid(id)
      if (res.code === '0000' && res.data) {
        const detail = res.data
        this.form.id = detail.id
        this.form.snapshotName = detail.snapshotName
        this.form.snapshotType = detail.snapshotType.toString()
        this.form.equipmentName = detail.equipmentName
        this.form.subPartName = detail.subPartName
        this.form.dateRange = [detail.startTime, detail.endTime]
        this.form.remark = detail.remark
      }
    },

    async fetchDetailTable(id) {
      this.loading = true
      const res = await queryFaultDetailDataById(id)
      this.tableData = []
      if (res.code === '0000' && res.data) {
        res.data.forEach((v) => {
          this.tableData.push(v.detail)
        })
      }
      this.loading = false
      this.details = this.tableData
      this.total = this.tableData.length
    },

    async saveChange(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          if(this.details.length===0){
            this.$message.warning('请至少添加一个采集项')
            return
          }
          let params = {
            snapshot: {
              id: this.form.id,
              snapshotName: this.form.snapshotName,
              snapshotType: this.form.snapshotType,
              subPartName: this.form.subPartName,
              equipmentName: this.form.equipmentName,
              startTime: this.form.dateRange[0],
              endTime: this.form.dateRange[1],
              remark: this.form.remark,
            },
            details: this.details,
          }
          if (this.mode === 'edit') {
            const res = await updateSnapshot(params)
            if (res.data) {
              faultSnapshotSync(this.form.id).then((res) => {
                this.$router.push({ path: '/analyse/faultSnapshot' })
              })
            }
          } else {
            const res = await faultSnapshotAdd(params)
            if (res.data) {
              faultSnapshotSync(res.data).then((res) => {
                this.$router.push({ path: '/analyse/faultSnapshot' })
              })
            }
          }
        } else {
          return false
        }
      })
    },
    goBack() {
      this.$router.push({ path: '/analyse/faultSnapshot' })
    },
    addRow() {

      if(!this.form.equipmentName){
        this.$message.warning('请先选择设备名称')
        return
      }

      if(!this.form.dateRange || this.form.dateRange.length!==2){
        this.$message.warning('请先选择开始时间和结束时间')
        return
      }

      // 重置表单
      this.dialogForm = {
        equipmentPartName: '',
        subPartName: '',
        sensorId: '',
        dataPointId: '',
      }
      // 清空下拉选项
      this.subPartNameOptins = []
      this.sensorNameOptins = []
      this.dataPointIdOptins = []

      // 清空图表数据
      this.dialogVisible = true
    },
    async deleteItem(row) {
      const { type, id } = this.$route.query

      if(row.id) {
        const res = await faultSnapshotDetailsDel(row.id)
        if (res) {
          this.fetchDetailTable(id)
        }
      }
      this.details = this.tableData.filter((item) => item.dataPointId !== row.dataPointId)
      this.tableData = [...this.details]
      this.total = this.tableData.length
    },
    saveRow() {
      this.dialogVisible = false
      this.details = this.tableData
      if (this.dialogForm.dataPointId) {
        let obj = {
          snapshotId: this.form.id,
          equipmentPartName: this.dialogForm.equipmentPartName,
          subPartName: this.dialogForm.subPartName,
          sensorId: this.dialogForm.sensorId,
          dataPointId: this.dialogForm.dataPointId,
        }
        this.details.push(obj)
      }
      this.tableData = this.details
      this.total = this.details.length
    },

    changeEquipmentName(val) {
      this.equipmentPartNameOptions = []
      this.subPartNameOptins = []
      this.form.equipmentPartName = ''
      this.form.subPartName = ''
      getCondition({
        // sign: 'EQUIPMENTPART',
        // area: this.form.area,
        // equipmentName: val,
        area: 'EXT',
        equipmentName: 'EXTRU03',
        sign: 'EQUIPMENTPART',
      }).then((res) => {
        this.equipmentPartNameOptions = res.data.map((item) => {
          return {
            id: item,
            value: dictMap[item][this.lan] || item,
          }
        })
      })
    },
    changeEquipmentPartName(val) {
      this.subPartNameOptins = []
      this.form.subPartName = ''
      this.dialogForm.subPartName = ''
      this.dialogForm.sensorId = ''
      this.dialogForm.dataPointId = ''

      getCondition({
        sign: 'SUBPART',
        area: this.dialogForm.area,
        equipmentName: this.dialogForm.equipmentName,
        equipmentPartName: val,
      }).then((res) => {
        this.subPartNameOptins = res.data.map((item) => {
          return {
            id: item,
            value: dictMap[item][this.lan] || item,
          }
        })
      })
    },

    // 切换子部件
    changeSubPartName(){
      getSensorList({
        current: 1,
        pageSize: -1,
        search: this.dialogForm.subPartName
      }).then(res=>{
        this.sensorNameOptins = res.data.records.map(item=>({
          id: item.sensorId,
          value: item.sensorName
        }))
      })
    },

    // 切换传感器
    sensorChange(){
      getdataPointList({
        current: 1,
        pageSize: -1,
        search: this.dialogForm.sensorId
      }).then(res=>{
        this.dataPointIdOptins = res.data.records.map(item=>({
          id: item.dataPointId,
          value: item.dataPointId
        }))
      })
    },

    // 采集点刷新
    dataPointChange() {
      this.fetchEsDataById()
    },
    // 获取es折线图
    fetchEsDataById() {
      this.chartLoading = true
      esDataById({
        startTime: this.form.dateRange[0],
        endTime: this.form.dateRange[1],
        dataPointId: this.dialogForm.dataPointId,
      }).then((res) => {
        if (res.code === '0000' && Array.isArray(res.data)) {
          // 去重并格式化
          const map = new Map()
          res.data.forEach((item) => {
            if (!map.has(item.dateTime)) {
              // 只取时:分:秒
              const time = item.dateTime.split(' ')[1]
              map.set(item.dateTime, {
                name: time,
                value: item.value,
              })
            }
          })

          // 转成数组赋值给 chartData
          this.chartData = Array.from(map.values())
        }
        this.chartLoading = false
      }).catch(()=>{
        this.chartLoading = false
      })
    },

    // 分页加载当前页数据
    loadPageData() {
      const start = (this.currentPage - 1) * this.pageSize
      const end = start + this.pageSize
      this.tableData = this.mockData().slice(start, end)
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.loadPageData()
    },

    handleCurrentChange(val) {
      this.currentPage = val
      this.loadPageData()
    },

    toDetail(row) {
      console.log('查看详情', row)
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
.chart-area {
  width: 100%;
  height: 300px;
}
</style>
