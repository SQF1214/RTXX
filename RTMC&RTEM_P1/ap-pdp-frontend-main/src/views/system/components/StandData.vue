<template>
  <div class="standData">
    <div class="standDataFoot" style="margin-bottom:20px">
      <!-- <el-select v-model="rootName" :placeholder="$t('daily.userScreen')">
        <el-option
          v-for="item in options"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select> -->
      <el-date-picker
        v-model="daterange"
        type="datetimerange"
        format="yyyy-MM-ddTHH:mm:ss"
        value-format="yyyy-MM-ddTHH:mm:ss"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
        :default-time="['00:00:00', '23:59:59']"
      />
      <el-button
        type="primary"
        style="margin-left: 10px;"
        @click="getLogList"
      >查询</el-button>
      <!-- <el-button type="primary" @click="exportLog">{{ $t('daily.export') }}</el-button> -->
    </div>
    <el-row>
      <el-table
        v-loading="loading"
        :data="tableData"
        @selection-change="handleSelectionChange"
      >
        <el-table-column prop="operation" label="日志描述" />
        <el-table-column
          prop="params"
          label="入参"
        />
        <el-table-column
          prop="createTime"
          label="日志时间"
          :formatter="$formatDate"
        />

        <el-table-column prop="username" label="操作用户" />
      </el-table>
      <el-pagination
        background
        :current-page.sync="currentPage"
        layout="total, prev, pager, next"
        :total="total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </el-row>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
import { getLogList } from '@/api/system'
export default {
  data() {
    return {
      loading: false,
      rootName: '',
      options: [],
      daterange: [],
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0
    }
  },
  computed: {
    ...mapGetters([
      'baseIp'
    ])
  },
  mounted() {
    this.getLogList()
  },
  methods: {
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
        startDate: this.daterange ? this.daterange[0] : '',
        endDate: this.daterange ? this.daterange[1] : ''
      }
      getLogList(datas, this.currentPage, this.pageSize)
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

<style scoped>

</style>
