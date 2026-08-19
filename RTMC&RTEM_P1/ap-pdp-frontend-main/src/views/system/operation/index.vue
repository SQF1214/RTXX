<template>
  <div class="operation">
    <div class="operation-search" style="margin-bottom:20px">
      <div class="alert-tabs">
        <div
          class="alert-tab"
          :class="{ active: form.businessType === 'RTMC' }"
          @click="changeRoleType('RTMC')"
        >
          RTMC
        </div>
        <div
          class="alert-tab"
          :class="{ active: form.businessType === 'RTEM' }"
          @click="changeRoleType('RTEM')"
        >
          RTEM
        </div>
      </div>
      <el-select style="margin-right:10px;" clearable v-model="form.source" placeholder="请选择日志类型" @change="search">
        <el-option
          v-for="item in sourceList"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
      <el-input v-model="form.keyword" style="width:200px;margin-right:10px;" placeholder="用户模糊搜索" suffix-icon="el-icon-search" @change="search"></el-input>
      <el-date-picker
        clearable
        v-model="daterange"
        type="datetimerange"
        format="yyyy-MM-ddTHH:mm:ss"
        value-format="yyyy-MM-ddTHH:mm:ss"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
        :default-time="['00:00:00', '23:59:59']"
        @change="search"
      />
      <el-button
        type="primary"
        style="margin-left: 10px;"
        @click="reset"
      >重置</el-button>
      <!-- <el-button type="primary" @click="exportLog">{{ $t('daily.export') }}</el-button> -->
    </div>
    <el-row>
      <el-table
        v-loading="loading"
        :data="tableData"
        row-key="id"
        :row-class-name="iconHide"
        :expand-row-keys="expands" 
        @row-click="clickRowHandle"
      >
        <el-table-column type="expand">
          <template slot-scope="scope">
            <div class="detail" v-if="hasOld(scope.row.params)">
              <h5>原数据</h5>
              <div class="item">
                <div class="detail-item" v-for="(item, index) in getOldValue(scope.row.params, scope.row.operation)" :key="index">
                  <span class="label">{{ item.label }}</span> 
                  :
                  <span calss="value">{{ item.value }}</span>
                </div>
              </div>
              <template v-for="(item, index) in getOldSecond(scope.row.params)">
                <h5>采集点配置{{ index + 1 }}</h5>
                <div class="item">
                  <div class="detail-item" v-for="(it, index) in getSecondValue(item)" :key="index">
                    <span class="label">{{ it.label }}</span> 
                    :
                    <span calss="value">{{ it.value }}</span>
                  </div>
                </div>
              </template>
            </div>
            <div class="detail" v-if="hasNew(scope.row.params)">
              <h5>新数据</h5>
              <div class="item">
                <div class="detail-item" v-for="(item, index) in getValue(scope.row.params, scope.row.operation)" :key="index">
                  <span class="label">{{ item.label }}</span> 
                  :
                  <span calss="value">{{ item.value }}</span>
                </div>
              </div>

              <template v-for="(item, index) in getNewSecond(scope.row.params)">
                <h5>采集点配置{{ index + 1 }}</h5>
                <div class="item">
                  <div class="detail-item" v-for="(it, index) in getSecondValue(item)" :key="index">
                    <span class="label">{{ it.label }}</span> 
                    :
                    <span calss="value">{{ it.value }}</span>
                  </div>
                </div>
              </template>
            </div>
          </template>
        </el-table-column>
        <!-- <el-table-column
          prop="params"
          label="入参"
        /> -->
        <el-table-column prop="username" label="操作用户" />
        <el-table-column prop="roles" label="角色" width="300" />
        <el-table-column prop="source" label="日志类型">
          <template slot-scope="scope">
            <span>{{ sourceMap[scope.row.source] }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="operation" label="日志描述" />
        <el-table-column
          prop="createTime"
          label="日志时间"
          :formatter="$formatDate"
        />

        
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
    </el-row>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
import { getBisLog } from '@/api/system'
import dictMap from './dict'
import { getDictList } from '@/api/system'
export default {
  data() {
    return {
      expands: [],
      form: {
        businessType: null,
        source: null,
        keyword: null
      },
      sourceMap: {
        1: '登录登出',
        2: '数据配置',
        3: '报警配置',
        4: '报警处置',
        5: '手动取消报警'
      },
      sourceList: [{
        label: '登录登出',
        value: 1
      }, {
        label: '数据配置',
        value: 2
      }, {
        label: '报警配置',
        value: 3
      }, {
        label: '报警处置',
        value: 4
      }, {
        label: '手动取消报警',
        value: 5
      }],
      loading: false,
      rootName: '',
      options: [],
      daterange: [],
      tableData: [],
      currentPage: 1,
      pageSize: 20,
      total: 0,
      sensorList: [],
      guidetypeList: [],
      dataPointTypeList: [],
      dataTypeEnum: [{
        id: 87,
        name: 'int'
      }, {
        id: 88,
        name: 'float'
      }, {
        id: 89,
        name: 'string'
      }],
      alertType: [{
        id: '011',
        name: '单值'
      }, {
        id: '021',
        name: '差值'
      }, {
        id: '031',
        name: '电压三项不平衡'
      }, {
        id: '032',
        name: '电流三项不平衡'
      }, {
        id: '041',
        name: '采集故障'
      }, {
        id: '061',
        name: 'SKU能耗报警'
      }]
    }
  },
  computed: {
    ...mapGetters([
      'baseIp'
    ])
  },

  created(){
    this.getDictList('sensor_type')
    this.getDictList('data_point_type')
    this.getDictList('guidebook_type')
  },

  mounted() {
    this.getLogList()
  },
  methods: {

    async getDictList(type){
      const {data} = await getDictList({
        type: type,
        current: 1,
        size: -1,
      })
      if(type==='sensor_type'){
        this.sensorList = data.records
      }else if(type==='data_point_type'){
        this.dataPointTypeList = data.records
      }else{
        this.guidetypeList = data.records
      }

    },

    iconHide({ row }) {
      if (![2,3,4,5].includes(row.source)) {
        return 'icon-no'
      }
    },

    clickRowHandle(row, column, event) {
      if (this.expands.includes(row.id)) {
        this.expands = this.expands.filter((val) => val !== row.id)
      } else {
        this.expands = []   // 需要需求是每次只可展开一行 可打开此注释
        this.expands.push(row.id)
      }
    },

    reset(){
      this.currentPage = 1
      this.form = {
        businessType: null,
        source: null,
        keyword: null
      }
      this.getLogList()
    },

    search(){
      this.currentPage = 1
      this.getLogList()
    },

    changeRoleType(type){
      if (this.form.businessType === type) {
        this.form.businessType = null
        this.search()
        return
      }
      this.form.businessType = type
      this.search()
    },

    hasOld(params){
      let data = JSON.parse(params)
      if(data?.param?.oldData){
        return true
      }
      return false
    },

    hasNew(params){
      let data = JSON.parse(params)
      const body = JSON.parse(data.body)
      if(body.length){
        return true
      }
      return false
    },

    // 处理值
    getValueByType(data, key, operation){
      let dataList = []
       // 特殊处理sensorType
      if(key === 'sensorType'){
        dataList = this.sensorList
      }else if(key === 'dataPointType'){
        dataList = this.dataPointTypeList
      }else if(key === 'dataType'){
        dataList = this.dataTypeEnum
      }else if(key === 'type'){
        dataList = operation.includes('指导手册') ? this.guidetypeList : this.alertType
      }

      if(key === 'sensorType' || key === 'dataPointType' || key === 'dataType' || key === 'type'){
        if(data[key]){
          const obj = dataList.length>0?dataList.find(item=>item.id == data[key]): null
          return {
            label: dictMap[key],
            value: obj?obj.name : data[key]
          }
        }else{
          return null
        }
      }

      if(key in dictMap){
        if(data[key]){
          return {
            label: dictMap[key],
            value: data[key]
          }
        }
      }else{
        return null
      }
    },
    
    // 获取旧数据
    getOldValue(params, operation){
      let returnData = []
      let data = JSON.parse(params)
      const oldData = JSON.parse(data?.param?.oldData)
      Object.keys(oldData).forEach(key=>{
        const item = this.getValueByType(oldData, key, operation)
        if(item){
          returnData.push(item)
        }
      })
      returnData.sort((a, b) => a.label.localeCompare(b.label));
      return returnData
    },

    // 报警配置特殊处理获取old二级数据
    getOldSecond(params){
      let data = JSON.parse(params)
      const oldData = JSON.parse(data?.param?.oldData)
      const list = oldData?.alarmConfigurationDetailsList
      return list || []
    },

     // 报警配置特殊处理获取新数据二级数据
    getNewSecond(params){
      let data = JSON.parse(params)
      const bodyData = JSON.parse(data?.body)[0]
      const list = bodyData?.alarmConfigurationDetailsList
      return list || []
    },

    // 特殊处理报警配置二级
    getSecondValue(params){
      let returnData = []
      Object.keys(params).forEach(key=>{
        const item = this.getValueByType(params, key)
        if(item){
          returnData.push(item)
        }
      })
      returnData.sort((a, b) => a.label.localeCompare(b.label));
      return returnData
    },


    // 获取新数据
    getValue(params, operation){
      let returnData = []
      let data = JSON.parse(params)
      let bodyData = {}
      const param = data.param
      const body = JSON.parse(data.body)
      if(body.length){
        bodyData = body[0]
      }

      Object.keys(param).forEach(key=>{
        const item = this.getValueByType(param, key, operation)
        if(item){
          returnData.push(item)
        }
      })
      Object.keys(bodyData).forEach(key=>{
       const item = this.getValueByType(bodyData, key, operation)
        if(item){
          returnData.push(item)
        }
      })

      returnData.sort((a, b) => a.label.localeCompare(b.label));
      return returnData
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.getLogList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getLogList()
    },
    getLogList() {
      this.loading = true
      const datas = {
        businessType: this.form.businessType,
        source: this.form.source,
        isBusiness: true,
        keyword: this.form.keyword,
        startDate: this.daterange ? this.daterange[0] : '',
        endDate: this.daterange ? this.daterange[1] : ''
      }
      getBisLog(datas, this.currentPage, this.pageSize)
        .then(res => {
          this.tableData = res.data.records
          this.total = res.data.total
          this.loading = false
        })
        .catch(err => {
          console.log(err)
          this.loading = false
        })
    },

    exportLog() {
      if (this.multipleSelection.length === 0) {
        return this.$message.warning('请选择要导出的日志！')
      }
      this.confirmExportLog(this.multipleSelection)
    },
    confirmExportLog(ids) {
      window.location.href = `http://${this.baseIp}:7002/api/system/log/export?ids=${ids}`
    },
    handleSelectionChange(val) {
      const arr = []
      val.forEach(element => {
        arr.push(element.id)
      })
      this.multipleSelection = arr
    }
  }
}
</script>

<style lang="scss" scoped>
.detail{
  padding: 0 20px;
  h5{
    margin: 10px 0;
  }
  .item{
    display: flex;
    margin-bottom: 10px;
    flex-wrap: wrap;
    .detail-item{
      font-size: 14px;
      margin-right: 20px;
      margin-bottom: 5px;
      span{
        display: inline-block;
        &.label{
          text-align: right;
          color: #333333;
        }
        &.value{
          text-align: left;
          color: #000000;
        }
      }
     
    }
  }
}

.operation-search{
  display: flex;
}

.alert-tabs {
  width: 200px;
  display: flex;
  border: 1px solid #d9d9d9;
  margin-right: 10px;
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
  background: #FFF;

  & + .alert-tab {
    border-left: 1px solid #d9d9d9;
  }

  &.active {
    background: #edf4ff;
    color: #004ea8;
    font-weight: 600;
  }
}
// 第三步 css 修改样式
::v-deep .icon-no .el-table__expand-icon {
  display: none;
}
</style>
