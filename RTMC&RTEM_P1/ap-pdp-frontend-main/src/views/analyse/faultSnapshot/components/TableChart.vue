<template>
  <div class="table">
    <el-row>
      <el-col :span="24">
        <el-table v-loading="loading" :data="tableData">
          <el-table-column type="index" label="序号" />
          <el-table-column prop="snapshotName" label="快照名称" />
          <el-table-column prop="snapshotType" label="快照类型">
            <template slot-scope="scope">
              <span>{{ getName(scope.row.snapshotType) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="equipmentName" label="设备" />
          <el-table-column prop="remark" label="备注说明" />
          <el-table-column prop="createTime" label="创建时间" />
          <!-- <el-table-column prop="creator" label="创建人员" /> -->
          <el-table-column label="操作">
            <template slot-scope="scope">
              <el-button type="text" @click="toDetail(scope.row)" v-if="scope.row.syncType == 2">详情</el-button>
              <el-button type="text" @click="doSnapshot(scope.row)" v-if="scope.row.syncType == 0 || scope.row.syncType == 3">重试</el-button>
              <el-button
                type="text"
                @click="handleEdit(scope.row)"
                style="margin-right:10px;"
                v-if="scope.row.snapshotType != 0"
                >修改</el-button
              >
              <el-popconfirm
                title="确认要删除这条记录吗？"
                confirm-button-text="确定"
                cancel-button-text="取消"
                @confirm="deleteItem(scope.row)"
                v-if="scope.row.snapshotType != 0"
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
</template>

<script>
import { faultSnapshot, faultSnapshotDel, faultSnapshotSync } from '@/api/analyse/index.js'

export default {
  data() {
    return {
      loading: false,
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      pollTimer: null,
      serachForm: null,
      snapshotTypeList: [{
        id: '0',
        value: '故障快照'
      },{
        id: '1',
        value: '自定义快照'
      }], // 快照类型下拉
    }
  },

  activated(){
		this.fetchData()
	},

	deactivated(){
		// 组件销毁前清除定时器
		this.stopPolling()
	},

  methods: {

    // 备份快照
    doSnapshot(row) {
      faultSnapshotSync(row.id).then((res) => {
        this.startPolling()
      }) 
    },

    getName(type) {
      const data = this.snapshotTypeList.find((item) => item.id == type)
      return data ? data.value : type
    },

    // 启动轮询
    startPolling() {
      if (this.pollTimer) return
      this.pollTimer = setInterval(() => {
        this.fetchData()
      }, 10000)
    },

    // 停止轮询
    stopPolling() {
      if (this.pollTimer) {
        clearInterval(this.pollTimer)
        this.pollTimer = null
      }
    },
    async fetchData(params) {
      if(params){
        this.currentPage = 1
        this.serachForm = params
      }
      const { area, ...rest } = this.serachForm || {}
      this.loading = true
      const res = await faultSnapshot({
        pageNum: this.currentPage,
        pageSize: this.pageSize,
        ...rest,
      })
      if (res?.data) {
        this.tableData = res.data.records
        this.total = res.data.total
      }
      this.loading = false

      // 判断是否继续轮询
      let interval = false
      this.tableData.forEach(item => {
        if(item.syncType == 0 || item.syncType == 1){
          interval = true
        }
      })
      if(interval){
        this.startPolling()
      }else{
        this.stopPolling()
      }

      // if (first && first.syncType === '0' && first.syncType === '1') {
      //   this.startPolling()
      // }else{
      //   this.stopPolling()
      // }
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.fetchData()
    },

    handleCurrentChange(val) {
      this.currentPage = val
      this.fetchData()
    },

    toDetail(row) {
      console.log('查看详情', row)
      this.$router.push({
        path: '/analyse/faultSnapshot/detail',
        query: { id: row.id },
      })
    },
    handleEdit(row) {
      this.$router.push({
        path: '/analyse/faultSnapshot/edit',
        query: { id: row.id, type: 'edit' },
      })
    },
    deleteItem(row) {
      faultSnapshotDel(row.id).then((res) => {
        this.fetchData()
      })
    },
  },
}
</script>

<style lang="scss" scoped></style>
