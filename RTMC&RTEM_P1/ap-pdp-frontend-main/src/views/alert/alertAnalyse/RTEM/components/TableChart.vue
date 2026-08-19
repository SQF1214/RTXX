<template>
  <div class="xiot">
    <el-card>
      <el-row>
        <div class="export" @click="exportData" v-if="tableData.length > 0">
          &nbsp;
          导出
          <img src="@/assets/imgs/_export.png" alt="" />
        </div>
        <el-col :span="24">
          <el-table v-loading="loading" :data="tableData">
            <el-table-column prop="day" label="日期" />
            <el-table-column prop="time" label="时间" />
            <el-table-column prop="sku" label="SKU" />
            <el-table-column prop="currentEnergy" label="异常能耗(kwh)" />
            <el-table-column prop="avgEnergy" label="阈值(kwh)" />
          </el-table>
          <el-pagination
            background
            :current-page.sync="currentPage"
            layout="total, prev, pager, next"
            :total="total"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
          />
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script>
import {
  getSkuEnergyList,
} from '@/api/analyse'
import { exportExecl } from '@/utils/export.js'
export default {
  props: {
    timeRange: {
      type: [],
      default: () => [],
    },
    sku: {
      type: String,
      default: () => '',
    }
  },
  data() {
    return {
      value: '',
      loading: false,
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
    }
  },

  watch: {
    timeRange: {
      handler() {
        this.currentPage = 1
        this.fetchSkuList()
        this.loadPageData()
      },
      deep: true,
      immediate: true,
    },

    sku: {
       handler() {
        this.currentPage = 1
        this.fetchSkuList()
        this.loadPageData()
      },
    }
  },

  mounted() {
    this.fetchSkuList()
    this.loadPageData()
  },
  methods: {

    exportData(){
      exportExecl(
        {},
        `/alarm/alarm/gty/logAnalysis/export`,
        `SKU异常能耗明细`,
        'get',
        {
          startTime: this.timeRange[0],
          endTime: this.timeRange[1],
          name: this.sku,
        }
      )
    },

    fetchSkuList() {
      getSkuEnergyList({
        startTime: this.timeRange[0],
        endTime: this.timeRange[1],
        current: this.currentPage,
        size: this.pageSize,
        name: this.sku,
      }).then((res) => {
        this.tableData = res.data.records
        this.total = res.data.total
      })
    },
    // 分页加载
    loadPageData() {
      const start = (this.currentPage - 1) * this.pageSize
      const end = start + this.pageSize
    },
    handleSizeChange(val) {
      this.pageSize = val
      this.fetchSkuList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.fetchSkuList()
    },
  },
}
</script>

<style lang="scss" scoped>
.export {
  display: flex;
  float: right;
  align-items: center;
  margin: 10px 0;
  font-size: 14px;
  color: #004ea8;
  cursor: pointer;
}
</style>
