<template>
  <div class="xiot-container">
    <el-card>
      <div class="filter-container">
        <div class="right-button">
          <el-button type="primary" @click="handleAdd">添加</el-button>
        </div>
      </div>
      <el-row>
        <el-col :span="24">
          <el-table
            v-loading="loading"
            :data="tableData"
            @selection-change="handleSelectionChange"
          >
            <el-table-column prop="id" label="编号" />
            <el-table-column prop="pmDate" label="PM日期" />
             <el-table-column prop="startTime" label="开始时间" />
            <el-table-column prop="endTime" label="结束时间" />
            <el-table-column prop="pmNum" label="PM时间" />
            <el-table-column fixed="right" label="操作" width="150">
              <template slot-scope="scope">
                <el-button
                  type="text"
                  @click="handleEdit(scope.row)"
                >编辑</el-button>
                <el-button
                  type="text"
                  @click="deleteItem(scope.row)"
                >删除</el-button>
                <!-- <el-button
                  v-show="!scope.row.tenant_id"
                  type="text"
                  disabled
                  @click="deleteItem(scope.row)"
                >默认不可操作</el-button> -->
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
        </el-col>
      </el-row>
      <el-dialog
        :title="dialogType"
        :visible.sync="dialogVisible"
        width="600px"
      >
        <el-form
          ref="form"
          label-width="100px"
          :model="form"
          :rules="rules"
        >
          <el-form-item label="日期" prop="times">
             <el-date-picker
              v-model="form.times"
              type="datetimerange"
              align="right"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              @change="checkSameDay"
              :default-time="['08:00:00', '12:00:00']">
            </el-date-picker>
          </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="confirmDict('form')"
          >确 定</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import { pmSettingPage, pmSettingAdd, pmSettingDel } from '@/api/config/rtem'
const defaultForm = {
  id: '',
  times: [],
  startTime: null,
  endTime: null
}
export default {
  data() {
    return {
      form: Object.assign({}, defaultForm),
      value: '',
      loading: false,
      dialogVisible: false,
      dialogType: '添加',
      tableData: [],
      multipleSelection: [],
      rules: {
        pmDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
        pmNum: [{ required: true, message: '请输入PM时间(小时)', trigger: 'blur' }]
      },
      dictType: [],
      currentPage: 1,
      pageSize: 10,
      total: 0
    }
  },
  mounted() {
    this.initAll()
  },
  methods: {
    checkSameDay(val) {
      if (!val || val.length !== 2) return
      const start = val[0]
      const end = val[1]
      if (
        start.getFullYear() !== end.getFullYear() ||
        start.getMonth() !== end.getMonth() ||
        start.getDate() !== end.getDate()
      ) {
        this.$message.warning('只能选择同一天的时间段')
        this.form.times = []
      }
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.getPmSetting()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getPmSetting()
    },
    handleSelectionChange(val) {
      const arr = []
      val.forEach(element => {
        arr.push(element.id)
      })
      this.multipleSelection = arr
    },
    initAll() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      Promise.all([pmSettingPage(datas)])
        .then(([one, two]) => {
          this.loading = false
          // 获取字典列表
          this.tableData = one.data.records
          this.total = one.data.total
        })
        .catch(err => {
          console.log(err)
        })
    },
    search() {
      this.getPmSetting()
    },
    getPmSetting() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      pmSettingPage(datas)
        .then(res => {
          this.loading = false
          this.tableData = res.data.records
          this.total = res.data.total
        })
        .catch(err => {
          console.log(err)
        })
    },
    handleAdd() {
      if (this.$refs['form'] !== undefined) {
        this.$refs['form'].resetFields()
      }
      this.form = Object.assign({}, defaultForm)
      this.dialogType = '添加'
      this.dialogVisible = true
    },
    handleEdit(scope) {
      if (this.$refs['form'] !== undefined) {
        this.$refs['form'].resetFields()
      }
      this.form = Object.assign({}, defaultForm)
      this.dialogType = '编辑'

      this.form.id = scope.id
      this.form.startTime = scope.startTime
      this.form.endTime = scope.endTime
      this.form.times = [scope.startTime, scope.endTime]
      this.dialogVisible = true
    },

    formatDate(date) {
      if (!date) return ''
      date = new Date(date)
      // date 为 Date 类型
      const y = date.getFullYear()
      const m = String(date.getMonth() + 1).padStart(2, '0')
      const d = String(date.getDate()).padStart(2, '0')
      const h = String(date.getHours()).padStart(2, '0')
      const min = String(date.getMinutes()).padStart(2, '0')
      const s = String(date.getSeconds()).padStart(2, '0')
      return `${y}-${m}-${d} ${h}:${min}:${s}`
    },

    confirmDict(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          const datas = {
            id: this.form.id || '',
            startTime: this.formatDate(this.form.times[0]),
            endTime: this.formatDate(this.form.times[1]),
          }
          await pmSettingAdd(datas)
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          this.getPmSetting()
        } else {
          return false
        }
      })
    },
    // 删除单条
    deleteItem(row) {
      this.$confirm('是否删除该条数据？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => { 
        pmSettingDel({
          id: row.id
        }).then(res=>{
          this.$message({
            type: 'success',
            message: `删除成功`
          })
          this.getPmSetting()
        })
      })
    },
  }
}
</script>
