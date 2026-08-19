<template>
  <div class="xiot-container">
    <el-card>
      <div class="filter-container" style="height: 32px">
        <!-- <el-input v-model="value" placeholder="输入关键字搜索" suffix-icon="el-icon-search" /> -->
        <div class="right-button">
          <el-button type="primary" @click="openDialog('添加')">添加</el-button>
          <el-button type="danger" @click="batchDeletion">删除</el-button>
        </div>
      </div>
      <el-row>
        <el-col :span="24">
          <el-table
            v-loading="loading"
            :data="tableData"
            @selection-change="handleSelectionChange"
          >
            <el-table-column type="selection" width="55" />
            <el-table-column prop="ip" label="IP地址" />
            <el-table-column prop="remark" label="备注" />
            <el-table-column
              prop="createTime"
              label="创建时间"
              :formatter="$formatDate"
            />
            <el-table-column prop="createName" label="创建人" />
            <el-table-column
              prop="updateTime"
              label="修改时间"
              :formatter="$formatDate"
            />
            <el-table-column prop="updateName" label="最后修改人" />
            <el-table-column fixed="right" label="操作" width="100">
              <template slot-scope="scope">
                <el-button
                  type="text"
                  @click="openDialog(scope.row)"
                >编辑</el-button>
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
        </el-col>
      </el-row>
      <el-dialog title="黑名单" :visible.sync="dialogVisible" width="600px">
        <el-form ref="form" label-width="100px" :model="form" :rules="rules">
          <el-form-item label="IP地址" prop="ip">
            <el-input v-model="form.ip" style="width: 95%" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input
              v-model="form.remark"
              type="textarea"
              style="width: 95%"
            />
          </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="submitForm('form')"
          >确 定</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import {
  getBlacklist,
  deleteBlacklist,
  addBlacklist,
  editBlacklist
} from '@/api/system'
export default {
  data() {
    const validateIp = (rule, value, callback) => {
      if (value === '') {
        callback(new Error('请输入ip地址'))
      } else {
        if (value !== '') {
          const reg = /^(?:(?:2[0-4][0-9]\.)|(?:25[0-5]\.)|(?:1[0-9][0-9]\.)|(?:[1-9][0-9]\.)|(?:[0-9]\.)){3}(?:(?:2[0-4][0-9])|(?:25[0-5])|(?:1[0-9][0-9])|(?:[1-9][0-9])|(?:[0-9]))$/
          if (!reg.test(value)) {
            callback(new Error('请输入有效的ip'))
          }
        }
        callback()
      }
    }
    return {
      value: '',
      title: '',
      loading: false,
      dialogVisible: false,
      tableData: [],
      multipleSelection: [],
      form: {
        ip: '',
        remark: '',
        createName: '',
        updateName: '',
        createBy: '',
        updateBy: ''
      },
      rules: {
        ip: [{ required: true, validator: validateIp, trigger: 'blur' }]
      },
      currentPage: 1,
      pageSize: 10,
      total: 0
    }
  },
  mounted() {
    this.getBlacklist()
  },
  methods: {
    handleSizeChange(val) {
      this.pageSize = val
      this.getBlacklist()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getBlacklist()
    },
    handleSelectionChange(val) {
      const arr = []
      val.forEach((element) => {
        arr.push(element.id)
      })
      this.multipleSelection = arr
    },
    getBlacklist() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      getBlacklist(datas)
        .then((res) => {
          this.tableData = res.data.records
          this.total = res.data.total
        })
        .catch((err) => {
          console.log(err)
        })
    },
    openDialog(opName) {
      if (opName === '添加') {
        this.title = '添加黑名单'
        if (this.$refs['form'] !== undefined) {
          this.resetForm('form')
        }
        this.form.ip = ''
        this.form.remark = ''
      } else {
        this.title = '编辑黑名单'
        this.form.ip = opName.ip
        this.form.remark = opName.remark
        // 获取创建人信息
        this.form.createBy = opName.createBy
        // 黑名单id
        this.form.id = opName.id
      }
      this.dialogVisible = true
    },
    submitForm(formName) {
      this.$refs[formName].validate((valid) => {
        if (valid) {
          if (this.title === '添加黑名单') {
            this.addBlacklist()
          } else {
            this.editBlacklist()
          }
        } else {
          return false
        }
      })
    },
    addBlacklist() {
      const datas = {
        ip: this.form.ip,
        remark: this.form.remark,
        createBy: JSON.parse(localStorage.getItem('userId')),
        updateBy: JSON.parse(localStorage.getItem('userId'))
      }
      addBlacklist(datas)
        .then((res) => {
          this.$message({
            type: 'success',
            message: '添加成功!'
          })
          this.dialogVisible = false
          // 重新获取黑名单列表
          this.getBlacklist()
        })
        .catch((err) => {
          console.log(err)
        })
    },
    editBlacklist() {
      const datas = {
        ip: this.form.ip,
        id: this.form.id,
        remark: this.form.remark,
        createBy: this.form.createBy,
        updateBy: JSON.parse(localStorage.getItem('userId'))
      }
      editBlacklist(datas)
        .then((res) => {
          this.$message({
            type: 'success',
            message: '更新成功!'
          })
          this.dialogVisible = false
          // 重新获取黑名单列表
          this.getBlacklist()
        })
        .catch((err) => {
          console.log(err)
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
      let delTotal = 0 // 删除的条数
      if (ids.length > 1) {
        confirm = '是否批量删除黑名单？'
        delTotal = ids.length
      } else {
        confirm = '是否删除该条黑名单记录？'
        delTotal = 1
      }
      const datas = ids.toString()
      this.$confirm(confirm, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        deleteBlacklist({ ids: datas })
          .then((res) => {
            this.$message({
              type: 'success',
              message: '删除成功!'
            })
            const totalPage = Math.ceil(
              (this.total - delTotal) / this.pageSize
            ) // 总页数
            this.currentPage =
              this.currentPage > totalPage ? totalPage : this.currentPage
            this.currentPage = this.currentPage < 1 ? 1 : this.currentPage
            // 刷新表格数据
            this.getBlacklist()
          })
          .catch((err) => {
            console.log(err)
          })
      })
    },
    resetForm(formName) {
      this.$refs[formName].resetFields()
    }
  }
}
</script>
