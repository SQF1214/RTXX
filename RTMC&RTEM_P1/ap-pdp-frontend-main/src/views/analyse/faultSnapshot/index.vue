<template>
  <div class="container">
    <el-card>
      <div class="form-area">
        <!-- 表单区域 -->
        <el-form ref="form" :model="form" :inline="true">
          <div class="form-row">
            <el-form-item>
              <el-select
                v-model="form.area"
                placeholder="请选择区域"
                @change="changeArea"
              >
                <el-option
                  v-for="item in areaOptions"
                  :key="item.id"
                  :label="item.value"
                  :value="item.id"
                >
                </el-option>
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-select
                style="width:270px"
                :disabled="!form.area"
                v-model="form.equipmentName"
                placeholder="请选择设备名称"
                @change="changeEquipmentName"
              >
                <el-option
                  v-for="item in equipmentNameOptions"
                  :key="item.id"
                  :label="item.value"
                  :value="item.id"
                >
                </el-option>
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-select v-model="form.snapshotType" placeholder="请选择类型">
                <el-option v-for="item in snapshotTypeList" :key="item.id" :label="item.value" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-input v-model="form.snapshotName" placeholder="请输入">
              </el-input>
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                icon="el-icon-search"
                @click="handleSearch"
                >查询</el-button
              >
              <el-button
                type="primary"
                icon="el-icon-refresh-right"
                @click="handleReset"
                >重置</el-button
              >
            </el-form-item>
          </div>

          <div class="form-row">
            <el-form-item>
              <el-button type="primary" icon="el-icon-plus" @click="addFault"
                >新建</el-button
              >
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="table-area">
        <TableChart ref="tableChart"></TableChart>
      </div>
    </el-card>
  </div>
</template>

<script>
import TableChart from './components/TableChart'
import dictMap from '@/assets/lang/dict.js'
import {
  getCount,
  getCondition,
  getAlarmList as getApi,
} from '@/api/alert/currentAlert'
import { getDictList } from '@/api/system'
import { mapGetters } from 'vuex'
export default {
  data() {
    // 表单字段的初始值
    return {
      areaOptions: [], // 区域下拉
      equipmentNameOptions: [], // 设备下拉
      equipmentPartNameOptions: [], // 部件下拉
      subPartNameOptins: [], // 子部件下拉
      snapshotTypeList: [{
        id: '0',
        value: '故障快照'
      },{
        id: '1',
        value: '自定义快照'
      }], // 快照类型下拉
      form: {
        area: '', // 区域
        equipmentName: '', // 设备名称
        equipmentPartName: '', // 部件名称
        snapshotType: '', // 快照类型
        snapshotName: '', // 快照名称
      },
    }
  },
  components: {
    TableChart,
  },

  computed: {
      ...mapGetters(['lan']),
  },

  mounted() {
    // this.getFaultTypeList()
    this.getConditionList()
  },
  methods: {

    // 获取快照类型
    // getFaultTypeList(){
    //   getDictList({type:'fault_snapshot', current: 1, size: -1}).then(res=>{
    //      this.snapshotTypeList = res.data.records.map(item=>({
    //       id: item.value,
    //       value: item.name
    //     }))
    //   })
    // },

    handleSearch() {
      // 查询逻辑
      this.$refs.tableChart.fetchData(this.form)
    },
    handleReset() {
      // 重置表单
      this.form = {
        equipmentName: '',
        partName: '',
        snapshotType: '',
        snapshotName: '',
      }
      this.$refs.tableChart.fetchData(this.form)
    },
    getConditionList(params = { sign: 'AREA' }) {
      getCondition(params).then((res) => {
        this.areaOptions = res.data.map((item) => {
          return {
            id: item,
            value: dictMap[item][this.lan] || item,
          }
        })
      })
    },
    changeArea(val) {
      this.equipmentNameOptions = []
      this.equipmentPartNameOptions = []
      this.subPartNameOptins = []
      this.form.equipmentName = ''
      this.form.equipmentPartName = ''
      this.form.subPartName = ''
      getCondition({
        sign: 'EQUIPMENT',
        area: val,
      }).then((res) => {
        this.equipmentNameOptions = res.data.map((item) => {
          return {
            id: item,
            value: dictMap[item][this.lan] || item,
          }
        })
      })
    },
    changeEquipmentName(val) {
      this.equipmentPartNameOptions = []
      this.subPartNameOptins = []
      this.form.equipmentPartName = ''
      this.form.subPartName = ''
      getCondition({
        sign: 'EQUIPMENTPART',
        area: this.form.area,
        equipmentName: val,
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
      getCondition({
        sign: 'SUBPART',
        area: this.form.area,
        equipmentName: this.form.equipmentName,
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
    addFault() {
      this.$router.push({ path: '/analyse/faultSnapshot/edit' })
    },
  },
}
</script>

<style lang="scss" scoped>
/* 按钮与表单的样式 */
.container {
  display: flex;
  flex-direction: column;
}

.form-area {
  margin-top: 10px;
}

/* 表单每行元素布局 */
// .form-row {
//   display: flex;
//   justify-content: space-between;
// }

/* 修正最后一个项目不再有右边距 */
.el-form-item:last-child {
  margin-right: 0;
}
</style>
