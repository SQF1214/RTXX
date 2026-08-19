<template>
  <!-- 数据配置 -->
  <div class="index">
    <el-tabs type="border-card" v-model="tabName" @tab-click="handleTab">
      <el-tab-pane
        v-for="(item, index) in tabs"
        :key="index"
        :label="item.label"
        :name="item.tabName"
      >
      </el-tab-pane>
    </el-tabs>
    <div class="tabs__content">
      <div class="form-flex form-wrap gap-4 items-center" style="margin-bottom: 20px">
        <el-input v-model="state.searchParam.search" @keyup.enter="search()" style="width: 265px;margin-right:10px" placeholder="请输入关键字" suffix-icon="el-icon-search" />
        <el-button class="query-btn" type="primary" icon="el-icon-search" @click="search()">查询</el-button>
        <el-button type="primary" @click="reset()">重置</el-button>
      </div>
      <!-- 表格按钮 -->
      <div class="form-flex form-wrap gap-4 items-center table-button">
        <el-button class="add-btn" type="primary" @click="handleClickBtn('add')"
          >新建</el-button
        >
      </div>
      <!-- 新增编辑表单弹窗 -->
      <listDialog
        ref="listDialog"
        v-if="state.dialogVisible"
        :dialogVisible.sync="state.dialogVisible"
        :key="tabName"
        :dialogTitle="
          state.formType === 'add' ? '新建' + dialogTitle : '编辑' + dialogTitle
        "
        :dialogType="state.formType"
        dialogWidth="600px"
        @resetForm="resetForm('dialog')"
        @dialogSubmit="dialogSubmit()"
      >
        <template slot="default">
          <component
            v-if="state.dialogVisible"
            :is="tabs[curTabIndex].pageName"
            :type="tabs[curTabIndex].type"
            :key="tabName"
            :dialogVisible="state.dialogVisible"
            :formType="state.formType"
            :formData="state.formData"
            :tabName="tabs[curTabIndex].tabName"
            :sensorIdOptions="sensorIdOptions"
            :sensorTypeOptions="sensorTypeOptions"
            :noticeAllList="noticeAllList"
            :dataPointTypeOptins="dataPointTypeOptins"
            :deviceAllList="deviceAllList"
            @fetchListBySubPartId="fetchListBySubPartId"
            ref="addFormRef"
          >
          </component>
        </template>
      </listDialog>
      <!-- 表格 -->
      <div class="main-box">
        <ListTable
          formName="dataConfig"
          @handleClickBtn="handleClickBtn"
          :tableData="state.tableData"
          :tableHeaders="state.tableHeaders"
          :handles="state.handles"
          :loading="state.loading"
        >
          <template v-slot:level="{ value }">
            <div class="levelBox1" v-if="value == 1">一般</div>
            <div class="levelBox2" v-else>严重</div>
          </template>
          <template v-slot:isEnabled="{ value }">
            <div class="levelBox1" v-if="value == true">激活</div>
            <div class="levelBox2" v-else>未激活</div>
          </template>
          <!-- <template v-slot:dgInventoryInfoId="{value}">
							测试
						</template> -->
        </ListTable>
      </div>
      <!-- 分页 -->
      <div class="pagination" v-if="state.isPageable">
        <el-pagination
          background
          layout="->,total, sizes, prev, pager, next, jumper"
          :page-size="state.pagination.pageSize"
          :page-sizes="state.pagination.pageSizes"
          :current-page="state.pagination.current"
          :total="state.pagination.total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        >
        </el-pagination>
      </div>
    </div>

    <!-- 导入工单 -->
    <ImportDialog
      :url="importUrl"
      :orderImport="orderImport"
      @handleImportantSuccess="handleImportantSuccess"
    ></ImportDialog>
  </div>
</template>

<script>
import { exportExecl, baseExport } from '@/utils/export.js'
import ListTable from '@/components/CommonTable/index'
import listTableMixin from '@/mixins/listTable.js'
import ListDialog from '@/components/listDialog/index'
import ImportDialog from '@/components/importDialog/index'
import AddSingle from './components/addSingle'
import AddDouble from './components/addDouble'
import AddVoltage from './components/addVoltage'
import AddCurrent from './components/addCurrent'
import AddFault from './components/addFault'
import AddSku from './components/addSku'
import AddVibration from './components/addVibration'
import { getDictList } from '@/api/system'

import {
  getPage,
  addConfiguration,
  updateConfiguration,
  deleteConfiguration,
  getListBySubPartId,
  getNoticePage
} from '@/api/alert/alertConfig.js'
import { getDeviceList } from '@/api/config/dataConfig'
export default {
  name: 'Index',

  components: {
    ListTable,
    ListDialog,
    AddSingle,
    AddDouble,
    AddVoltage,
    AddCurrent,
    ImportDialog,
    AddFault,
    AddSku,
    AddVibration
  },

  props: {},
  mixins: [listTableMixin],
  data() {
    return {
      dialogTitle: '报警',
      tabName: 'singleValue',
      curTabIndex: 0,
      importUrl: '',
      tabs: [
        {
          label: '单值',
          tabName: 'singleValue',
          pageName: 'AddSingle',
          type: '011',
        },
        {
          label: '差值',
          tabName: 'doubleValue',
          pageName: 'AddDouble',
          type: '021',
        },
        {
          label: '电压三相不平衡',
          tabName: 'voltage',
          pageName: 'AddVoltage',
          type: '031',
        },
        {
          label: '电流三相不平衡',
          tabName: 'electricity',
          pageName: 'AddCurrent',
          type: '032',
        },
        {
          label: '采集故障',
          tabName: 'fault',
          pageName: 'AddFault',
          type: '041',
        },
        {
          label: 'SKU能耗报警',
          tabName: 'skuEnergy',
          pageName: 'AddSku',
          type: '061',
        },
        {
          label: '振动报警',
          tabName: 'vibration',
          pageName: 'AddVibration',
          type: '071',
        },
      ],
      state: {
        searchParam: {
          type: '011',
          search: ''
        },
        // 初始化默认的查询参数
        searchInitParam: {
          search: '',
          type: '011',
        },
      },
      noticeAllList: [],
      sensorTypeOptions: [], // 传感器类型
      sensorIdOptions: [], // 传感器id下拉
      dataPointTypeOptins: [], // 采集点类型
      deviceAllList: [], // 设备类型(子部件id下拉列表)
      api: {
        getApi: getPage,
        addApi: addConfiguration,
        updateApi: updateConfiguration,
        delApi: deleteConfiguration,
      },
      headerConfigs: {
        singleValue: [
          // { prop: 'subPartId', label: '设备' },
          { prop: 'subPartId', label: '部件', width: '150px' },
          { prop: 'name', label: '报警名称' },
          { prop: 'level', label: '报警级别', slot: true, width: '100px' },
          { prop: 'description', label: '备注说明' },
          { prop: 'isEnabled', label: '是否激活', slot: true, width: '100px' },
          { prop: 'handles', label: '操作', fixed: 'right', width: '100px' },
        ],
        doubleValue: [
          { prop: 'subPartId', label: '部件', width: '150px' },
          { prop: 'name', label: '报警名称' },
          { prop: 'level', label: '报警级别', slot: true, width: '100px' },
          { prop: 'isEnabled', label: '是否激活', slot: true, width: '100px' },
          { prop: 'description', label: '备注说明' },
          { prop: 'handles', label: '操作', width: '100px' },
        ],
        voltage: [
          { prop: 'subPartId', label: '部件', width: '150px' },
          { prop: 'name', label: '报警名称' },
          { prop: 'level', label: '报警级别', slot: true, width: '100px' },
          { prop: 'isEnabled', label: '是否激活', slot: true, width: '100px' },
          { prop: 'description', label: '备注说明' },
          { prop: 'handles', label: '操作', width: '100px' },
        ],
        electricity: [
          { prop: 'subPartId', label: '部件', width: '150px' },
          { prop: 'name', label: '报警名称'  },
          { prop: 'level', label: '报警级别', slot: true, width: '100px' },
          { prop: 'isEnabled', label: '是否激活', slot: true, width: '100px' },
          { prop: 'description', label: '备注说明'  },
          { prop: 'handles', label: '操作', width: '100px' },
        ],
        fault: [
          { prop: 'subPartId', label: '部件', width: '150px' },
          { prop: 'name', label: '报警名称' },
          { prop: 'level', label: '报警级别', slot: true, width: '100px' },
          { prop: 'isEnabled', label: '是否激活', slot: true, width: '100px' },
          { prop: 'description', label: '备注说明' },
          { prop: 'handles', label: '操作', width: '100px' },
        ],
        skuEnergy: [
          { prop: 'name', label: '报警名称' },
          { prop: 'level', label: '报警级别', slot: true, width: '100px' },
          { prop: 'isEnabled', label: '是否激活', slot: true, width: '100px' },
          { prop: 'description', label: '备注说明' },
          { prop: 'handles', label: '操作', width: '100px' },
        ],
        vibration: [
          { prop: 'name', label: '报警名称' },
          { prop: 'level', label: '报警级别', slot: true, width: '100px' },
          { prop: 'isEnabled', label: '是否激活', slot: true, width: '100px' },
          { prop: 'description', label: '备注说明' },
          { prop: 'handles', label: '操作', width: '100px' },
        ]
      },
    }
  },

  mounted() {
    this.state.tableHeaders.splice(
      0,
      this.state.tableHeaders.length,
      ...this.headerConfigs[this.tabName]
    )
    this.state.handles = [
      // {
      // 	type: 'view',
      // 	label: '详情',
      // 	isShow: true,
      // },
      {
        type: 'edit',
        label: '编辑',
        isShow: true,
      },
      {
        type: 'delete',
        label: '删除',
        isShow: true,
      },
    ]
    this.search()
    this.fetcgDeviceList()
    this.fetcgNoticeConfigList()

    this.$eventBus.$on('refreshOptions', () => {
      // this.getSensorTypeOptions()
    })
  },

  methods: {
    // 类型转换
    convertAlarmType(index) {
      const map = {
        0: '011',
        1: '021',
        2: '031',
        3: '032',
        4: '041',
        5: '061',
        6: '071',
      }
      return map[index]
    },
    handleTab(tab, event) {
      this.state.pagination.current = 1
      this.state.pagination.total = 0
      this.dialogTitle = tab.label
      this.tabName = tab.name
      this.curTabIndex = tab.index
      this.sensorIdOptions = []
      this.state.tableHeaders.splice(
        0,
        this.state.tableHeaders.length,
        ...this.headerConfigs[this.tabName]
      )
      // this.changeApi(tab.name)
      this.state.searchParam.type = this.convertAlarmType(tab.index)
      this.state.searchInitParam.type = this.convertAlarmType(tab.index)
      this.search()
    },
    // changeApi(name) {
    //   this.api.getApi = apiMap.get[name]
    //   this.api.addApi = apiMap.add[name]
    //   this.api.updateApi = apiMap.update[name]
    //   this.api.delApi = apiMap.delete[name]
    // },
    // 转换
    transformToCascaderData(data) {
      try {
        // 创建映射表：按sapFunctionalLocation分组
        const locationMap = {}

        data.forEach((item) => {
          const locationKey = item.sapFunctionalLocation

          // 初始化分组（如果不存在）
          if (!locationMap[locationKey]) {
            locationMap[locationKey] = {
              value: locationKey,
              label: locationKey,
              children: [],
            }
          }

          // 添加子节点（保留所有subPartId，不去重）
          locationMap[locationKey].children.push({
            value: item.subPartId,
            label: `${item.subPartName}(${item.subPartId})`,
            // 可扩展：保留原始数据中的其他字段
          })
        })

        // 转换为数组格式
        return Object.values(locationMap)
      } catch (err) {
        console.log('transformToCascaderData err:', err)
      }
    },

    // 获取报警通知策略
    fetcgNoticeConfigList(){
      getNoticePage({ current: 1, pageSize: -1 }).then((res) => {
        this.noticeAllList = []
        if (res.data.records.length) {
          this.noticeAllList = res.data.records
        }
      })
    },

    // 获取子部件id数据
    fetcgDeviceList() {
      getDeviceList({ current: 1, pageSize: -1, search: '' }).then((res) => {
        this.deviceAllList = []
        if (res.data.records.length) {
          this.deviceAllList = this.transformToCascaderData(res.data.records)
        }
      })
    },

    // 根据子部件id获取传感器列表
    fetchListBySubPartId(id) {
      getListBySubPartId({
        subPartId: id,
      }).then((res) => {
        this.sensorIdOptions = []
        if (res.data.length) {
          this.sensorIdOptions = res.data.map((item) => {
            return {
              value: item.sensorId,
              id: item.sensorId,
            }
          })
        }
      })
    },
    // // 获取下拉类型
    // getSensorTypeOptions() {
    //   getSensorList({ current: 1, pageSize: -1, search: '' }).then((res) => {
    //     console.log('res', res)
    //     this.sensorIdOptions = []
    //     if (res.data.records.length) {
    //       this.sensorIdOptions = res.data.records.map((item) => {
    //         return {
    //           value: item.sensorId,
    //           id: item.sensorId,
    //         }
    //       })
    //     }
    //   })
    //   getDictList({
    //     type: 'sensor_type',
    //     current: 1,
    //     size: -1,
    //   }).then((res) => {
    //     this.sensorTypeOptions = res.data.records
    //     this.headerConfigs.doubleValue.forEach((item) => {
    //       if (item.prop === 'sensorType') {
    //         item.options = res.data.records
    //       }
    //     })
    //   })
    //   getDictList({
    //     type: 'data_point_type',
    //     current: 1,
    //     size: -1,
    //   }).then((res) => {
    //     this.dataPointTypeOptins = res.data.records
    //     this.headerConfigs.voltage.forEach((item) => {
    //       if (item.prop === 'dataPointType') {
    //         item.options = res.data.records
    //       }
    //     })
    //   })
    // },

    // 获取模板
    getImportTemplate() {
      exportExecl(
        {},
        `/device${uploadApi[this.tabName]}`,
        `${this.dialogTitle}模版`,
        'get'
      )
    },
    // 导出
    exportData() {
      exportExecl(
        {},
        `/device${exportApi[this.tabName]}`,
        `${this.dialogTitle}数据`,
        'get'
      )
    },
  },
}
</script>

<style lang="scss" scoped>
.index {
  width: 100%;
  height: calc(100vh - 70px);
  .el-tabs {
    // height: 100% !important;
  }
  .el-tab-pane {
    // height: 100% !important;
  }
  /deep/ .el-tabs__content {
    // height: 0px !important;
    padding: 0;
    // height: calc(100% - 70px) !important;
  }
  .tabs__content {
    height: calc(100vh - 120px) !important;
    padding: 15px;
    background-color: #fff;
  }
  .el-table__body-wrapper {
    // height: calc(100vh - 70px);
  }
}
.table-button {
  margin-bottom: 20px;
  width: 100%;
  .add-btn {
    margin-right: auto;
  }
}

.el-dropdown-selfdefine {
  background-color: #004ea8;
  border-color: #004ea8;
  border-radius: 3px;
  color: #fff;
}
/deep/ .demo-tabs .el-tabs__content {
  padding: 10px !important;
}
</style>
