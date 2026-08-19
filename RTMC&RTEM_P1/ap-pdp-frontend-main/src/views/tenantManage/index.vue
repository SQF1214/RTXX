<template>
  <div class="xiot-container">
    <el-card>
      <div class="permission-content">
        <el-row :gutter="20">
          <el-col :span="24">
            <div class="app-right">
              <div class="app-right-title">
                <div>
                  <el-button
                    type="primary"
                    class="delete-concept"
                    @click="addTenant"
                  >添加租户</el-button>
                  <el-button
                    type="primary"
                    class="delete-concept"
                    :disabled="multipleSelection.length===0"
                    @click="deleteMulti"
                  >批量删除</el-button>
                </div>
              </div>
              <div class="app-right-content">
                <el-row>
                  <el-table
                    v-loading="loading"
                    :data="tenantData"
                    style="width: 100%;margin-top:10px;"
                    @selection-change="handleSelectionChange"
                  >
                    <el-table-column type="selection" width="55" />
                    <el-table-column prop="tenantName" label="姓名" />
                    <el-table-column prop="tenantMobile" label="手机" />
                    <el-table-column
                      prop="createTime"
                      label="创建时间"
                      :formatter="$formatDate"
                    />
                    <el-table-column fixed="right" label="操作" width="150">
                      <template slot-scope="scope">
                        <el-button
                          type="text"
                          @click="handleUpdateUser(scope.row)"
                        >编辑</el-button>
                        <el-button
                          type="text"
                          @click="handleReset(scope.row)"
                        >重置密码</el-button>
                        <el-button
                          type="text"
                          @click="handleDelete(scope.row)"
                        >删除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                  <el-pagination
                    background
                    :current-page.sync="pageInfo.current"
                    layout="total, prev, pager, next"
                    :total="pageInfo.total"
                    @current-change="handleCurrentChange"
                  />
                </el-row>
              </div>
            </div>
          </el-col>
        </el-row>
      </div>
    </el-card>
    <el-dialog
      :title="dialogType === '编辑' ? '编辑租户' : '添加租户'"
      :visible.sync="dialogVisible"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form ref="tenantForm" label-width="100px" :model="tenant" :rules="rules">
        <el-form-item label="租户名称" prop="tenantName">
          <el-input v-model.trim="tenant.tenantName" style="width: 95%;" />
        </el-form-item>
        <el-form-item label="联系方式" prop="tenantMobile">
          <el-input v-model.trim="tenant.tenantMobile" style="width: 95%;" />
        </el-form-item>
        <el-form-item label="邮箱地址" prop="tenantMail">
          <el-input v-model.trim="tenant.tenantMail" style="width: 95%;" />
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button
          v-repeatClick
          type="primary"
          @click="confirmTenant('tenantForm')"
        >确 定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import {
  tenantList,
  addTenant,
  updateTenant,
  deleteTenant,
  resetPassword
} from '@/api/system'
const defaultTenant = {
  tenantId: '',
  tenantName: '',
  tenantMobile: '',
  tenantMail: ''
}
export default {
  data() {
    const validateMobilePhone = (rule, value, callback) => {
      if (value === '') {
        callback(new Error('请输入手机号'))
      } else {
        if (value !== '') {
          let reg = /^1[3456789]\d{9}$/
          if (!reg.test(value)) {
            callback(new Error('请输入有效的手机号码'))
          }
        }
        callback()
      }
    }

    return {
      tenantData: [],
      tenant: Object.assign({}, defaultTenant),

      dialogType: '添加',
      loading: false,
      pageInfo: {
        current: 1,
        size: 10,
        total: 0
      },
      multipleSelection: [],
      dialogVisible: false,
      positionList: [
        {
          id: 1,
          name: '职位1'
        },
        {
          id: 2,
          name: '职位2'
        }
      ],
      rules: {
        tenantName: [
          { required: true, message: '请输入租户名称', trigger: 'blur' }
        ],
        tenantMobile: [
          { validator: validateMobilePhone, required: true, trigger: 'blur' }
        ],
        tenantMail: [
          { required: true, type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
        ]
      }
    }
  },
  mounted() {
    this.getTenantList()
  },
  methods: {

    // 获取租户列表
    getTenantList() {
      tenantList({
        current: this.pageInfo.current,
        size: this.pageInfo.size
      }).then(res => {
        if (res.data.records.length === 0 && this.pageInfo.current > 1) {
          this.pageInfo.current--
          this.getTenantList()
        }
        this.pageInfo.total = res.data.total
        this.tenantData = res.data.records
      })
    },

    // 添加租户dialog
    addTenant() {
      if (this.$refs['tenantForm'] !== undefined) {
        this.$refs['tenantForm'].resetFields()
      }
      this.dialogType = '添加'
      this.dialogVisible = true
    },

    async confirmTenant(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          const isEdit = this.dialogType === '编辑'
          let params = {
            tenantId: this.tenant.tenantId,
            tenantName: this.tenant.tenantName,
            tenantMobile: this.tenant.tenantMobile,
            tenantMail: this.tenant.tenantMail
          }
          if (isEdit) {
            await updateTenant(params) // 编辑用户
          } else {
            delete params.tenantId
            await addTenant(params) // 添加用户
          }
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          // 获取用户列表
          this.getTenantList(this.departmentId)
        } else {
          return false
        }
      })
    },

    handleCurrentChange(currentPage) {
      this.pageInfo.current = currentPage
      this.getTenantList()
    },

    async handleUpdateUser(scope) {
      if (this.$refs['userForm'] !== undefined) {
        this.$refs['userForm'].resetFields()
      }
      this.user = Object.assign({}, defaultTenant)
      this.dialogType = '编辑'
      // 展示可编辑数据
      this.tenant.tenantId = scope.tenantId
      this.tenant.tenantName = scope.tenantName
      this.tenant.tenantMobile = scope.tenantMobile
      this.tenant.tenantMail = scope.tenantMail
      this.dialogVisible = true
    },

    async handleDelete(scope) {
      this.$confirm('是否删除该租户？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
        .then(async() => {
          await deleteTenant({ tenantIdList: ([scope.tenantId]).toString() })
          this.$message({
            type: 'success',
            message: '删除成功'
          })
          // 获取用户列表
          this.getTenantList()
        })
        .catch(err => {
          console.log(err)
        })
    },

    deleteMulti() {
      this.$confirm('是否批量删除租户？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
        .then(async() => {
          await deleteTenant({ tenantIdList: this.multipleSelection.toString() })
          this.$message({
            type: 'success',
            message: '删除成功'
          })
          // 获取用户列表
          this.getTenantList()
        })
        .catch(err => {
          console.log(err)
        })
    },

    handleSelectionChange(val) {
      const arr = []
      val.forEach(element => {
        arr.push(element.tenantId)
      })
      this.multipleSelection = arr
    },

    handleReset(row) {
      this.$confirm('是否重置密码？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
        .then(async() => {
          await resetPassword({ ids: [row.userId].toString() })
          this.$message({
            type: 'success',
            message: '重置密码成功'
          })
          // 获取用户列表
          this.getTenantList()
        })
        .catch(err => {
          console.log(err)
        })
    }
  }
}
</script>

<style lang="scss" scoped>
.select-icon {
  height: 6em;
  width: 6em;
}
</style>
