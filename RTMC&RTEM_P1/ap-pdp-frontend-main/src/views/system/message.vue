<template>
  <div class="xiot-container">
    <el-card>
      <div class="filter-container">
        <el-input
          v-model="keyword"
          placeholder="输入关键字搜索"
          suffix-icon="el-icon-search"
          @change="search"
        />
        <div class="right-button">
          <el-button type="primary" @click="sendMsg">发送</el-button>
          <el-button type="danger" @click="batchDeletion">删除</el-button>
        </div>
      </div>
      <el-row>
        <el-table
          v-loading="loading"
          :data="tableData"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="55" />
          <el-table-column prop="title" label="标题" />
          <el-table-column prop="content" label="内容" />
          <el-table-column prop="sender" label="发送人" />
          <el-table-column prop="receivers" label="接收人" />
          <el-table-column
            prop="createTime"
            label="创建时间"
            :formatter="$formatDate"
          />
          <el-table-column fixed="right" label="操作" width="100">
            <template slot-scope="scope">
              <el-button
                type="text"
                @click="deleteItem(scope.row)"
              >删除</el-button>
            </template>
          </el-table-column>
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
      <el-dialog title="发送消息" :visible.sync="dialogVisible" width="600px">
        <el-form
          ref="nodeForm"
          label-width="80px"
          :model="msgForm"
          :rules="rules"
        >
          <el-form-item label="标题">
            <el-input v-model="msgForm.title" style="width: 95%;" />
          </el-form-item>
          <el-form-item label="内容" prop="content">
            <el-input
              v-model="msgForm.content"
              :autosize="{ minRows: 2, maxRows: 4 }"
              type="textarea"
              placeholder="内容"
              style="width: 95%;"
            />
          </el-form-item>
          <el-form-item label="收件人" prop="receivers">
            <el-select
              v-model="msgForm.receivers"
              placeholder="请选择收件人"
              style="width: 95%;"
            >
              <el-option
                v-for="item in allUsers"
                :key="item.userId"
                :label="item.username"
                :value="item.username"
              />
            </el-select>
          </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="confirmSend('nodeForm')"
          >确 定</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import { getMsgList, deleteMsg, sendMsg, getAllUser } from '@/api/system'
const defaultMsg = {
  title: '',
  content: '',
  sender: '',
  receivers: ''
}
export default {
  data() {
    return {
      msgForm: Object.assign({}, defaultMsg),
      loading: false,
      keyword: '',
      dialogVisible: false,
      tableData: [],
      multipleSelection: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      allUsers: [],
      receiverList: [],
      rules: {
        content: [{ required: true, message: '请输入内容', trigger: 'blur' }],
        receivers: [
          { required: true, message: '请选择收件人', trigger: 'change' }
        ]
      }
    }
  },
  mounted() {
    this.initAll()
  },
  methods: {
    handleSizeChange(val) {
      this.pageSize = val
      this.getMsgList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getMsgList()
    },
    search() {
      this.getMsgList()
    },
    initAll() {
      this.loading = true
      const keyword = this.keyword ? this.keyword : ''
      Promise.all([
        getMsgList({}, this.currentPage, this.pageSize, keyword),
        getAllUser({})
      ])
        .then(([one, two]) => {
          // 获取消息列表
          if (one.data !== null) {
            this.tableData = one.data.records
            this.total = one.data.total
          }
          this.loading = false
          // 获取全部用户
          this.allUsers = two.data
        })
        .catch(err => {
          console.log(err)
        })
    },
    async getMsgList() {
      this.loading = true
      const keyword = this.keyword ? this.keyword : ''
      const { data } = await getMsgList(
        {},
        this.currentPage,
        this.pageSize,
        keyword
      )
      this.loading = false
      if (data !== null) {
        this.tableData = data.records
        this.total = data.total
      }
    },
    sendMsg() {
      this.msgForm = Object.assign({}, defaultMsg)
      this.dialogVisible = true
    },
    confirmSend(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          this.msgForm.sender = localStorage.getItem('userName')
          await sendMsg(this.msgForm)
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: '发送成功'
          })
          // 获取信息列表
          this.getMsgList()
        } else {
          return false
        }
      })
    },
    // 删除单条
    deleteItem(row) {
      const ids = []
      ids.push(row.id)
      this.confirmDeletion(ids)
    },
    // 批量删除
    batchDeletion() {
      if (this.multipleSelection.length === 0) {
        return this.$message.warning('请选择要删除的记录！')
      }
      this.confirmDeletion(this.multipleSelection)
    },
    // 确认删除
    confirmDeletion(ids) {
      let confirm = ''
      let delTotal = 0
      if (ids.length > 1) {
        confirm = '是否批量删除信息？'
        delTotal = ids.length
      } else {
        confirm = '是否删除该条信息记录？'
        delTotal = 1
      }
      const datas = ids.toString()
      this.$confirm(confirm, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async() => {
        await deleteMsg({ ids: datas })
        const totalPage = Math.ceil((this.total - delTotal) / this.pageSize) // 总页数
        this.currentPage =
          this.currentPage > totalPage ? totalPage : this.currentPage
        this.currentPage = this.currentPage < 1 ? 1 : this.currentPage
        this.$message({
          type: 'success',
          message: '删除成功'
        })
        // 获取信息列表
        this.getMsgList()
      })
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
