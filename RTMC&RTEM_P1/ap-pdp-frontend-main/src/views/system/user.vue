<template>
  <div class="xiot-container">
    <el-card>
      <div class="permission-content">
        <el-row :gutter="20">
          <el-col :span="7">
            <div v-loading="loadingTree" class="page-wrapper">
              <div class="filterText">
                <el-input v-model="filterText" placeholder="部门关键字搜索" suffix-icon="el-icon-search" />
              </div>
              <el-row type="flex" justify="space-between" style="margin-top:10px">
                <el-button type="primary" @click="handleAddUser">添加用户</el-button>
              </el-row>
              <el-tree
                ref="tree"
                class="filter-tree"
                :data="departmentTree"
                node-key="departmentId"
                :highlight-current="true"
                default-expand-all
                :expand-on-click-node="false"
                :filter-node-method="filterNode"
                @node-click="getCurrentNode"
              >
                <span slot-scope="{ data }" class="custom-tree-node">
                  <span>{{ data.name }}</span>
                </span>
              </el-tree>
            </div>
          </el-col>
          <el-col :span="17">
            <div v-if="departmentId !== ''" class="app-right">
              <div class="app-right-title">
                <el-input v-model="search" style="width:200px" placeholder="用户关键字搜索" suffix-icon="el-icon-search" @change="getUserList" />
                <div style="float: right">
                  <el-button
                    type="primary"
                    class="delete-concept"
                    @click="handleReset"
                  >重置密码</el-button>
                  <el-button
                    type="primary"
                    class="delete-concept"
                    @click="handleDisable"
                  >冻结</el-button>
                  <el-button
                    type="primary"
                    class="delete-concept"
                    @click="handleEnable"
                  >解除冻结</el-button>
                  <el-button 
                    class="query-btn" 
                    type="primary" 
                    icon="el-icon-export" 
                    @click="exportData()">
                    导出
                  </el-button>
                </div>
              </div>
              <div class="app-right-content">
                <el-row>
                  <el-table
                    v-loading="loading"
                    :data="
                      tableData.slice(
                        (currentPage - 1) * pageSize,
                        currentPage * pageSize
                      )
                    "
                    style="width: 100%;margin-top:10px;"
                    @selection-change="handleSelectionChange"
                  >
                    <el-table-column type="selection" width="55" />
                    <el-table-column prop="username" label="姓名" />
                    <el-table-column prop="mail" label="邮箱" />
                    <el-table-column prop="roleList" label="角色">
                       <template slot-scope="scope">
                        <span v-for="(item,index) in scope.row.roleList" :key="index">{{ item.name +(index === scope.row.roleList.length - 1 ? '' : ',')}}</span>
                      </template>
                    </el-table-column>
                    <el-table-column
                      prop="createTime"
                      label="创建时间"
                      :formatter="$formatDate"
                    />
                    <el-table-column
                      prop="status"
                      label="状态"
                      :formatter="formatDisplay"
                    />
                    <el-table-column fixed="right" label="操作" width="100">
                      <template slot-scope="scope">
                        <el-button
                          type="text"
                          @click="handleUpdateUser(scope.row)"
                        >编辑</el-button>
                        <el-button
                          type="text"
                          @click="handleDelete(scope.row)"
                        >删除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                  <el-pagination
                    background
                    :current-page.sync="currentPage"
                    layout="total, prev, pager, next"
                    :total="tableData.length"
                    @current-change="handleCurrentChange"
                  />
                </el-row>
              </div>
            </div>
            <div v-else class="app-right">
              <div class="select-tip">
                <svg-icon icon-class="select" class="select-icon" />
                <div class="select-word">请从左侧选择部门</div>
              </div>
            </div>
          </el-col>
        </el-row>
      </div>
    </el-card>
    <el-dialog
      :title="dialogType === '编辑' ? '编辑用户' : '添加用户'"
      :visible.sync="dialogVisible"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form ref="userForm" :label-width="lan=='zh'?'120px':'190px'" :model="user" :rules="rules">
        <el-form-item label="部门" prop="departmentName">
          <el-input
            v-model="user.departmentName"
            style="width: 95%;"
            :disabled="true"
          />
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model.trim="user.username" style="width: 95%;" />
        </el-form-item>
        <el-form-item v-if="dialogType !== '编辑'" label="密码" prop="password">
          <el-input v-model.trim="user.password" type="password" clearable style="width: 95%;" :disabled="dialogType === '编辑'" />
        </el-form-item>
        <el-form-item label="角色" prop="roleList">
          <el-select
            v-model="user.roleList"
            multiple
            placeholder="请选择角色"
            style="width: 95%;"
          >
            <el-option
              v-for="item in roleList"
              :key="item.roleId"
              :label="item.name"
              :value="item.roleId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="邮箱" prop="mail">
          <el-input v-model.trim="user.mail" style="width: 95%;" />
        </el-form-item>
        <el-form-item label="是否启用">
          <el-switch v-model="user.status" />
        </el-form-item>
        <el-form-item label="是否接受通知">
          <el-switch v-model="user.receiveNotifications" />
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button
          v-repeatClick
          type="primary"
          @click="confirmUser('userForm')"
        >确 定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import {
  GetDepartmentTree,
  getRoleList,
  getUserInfoByDptId,
  updateUser,
  addUser,
  getUserInfo,
  resetPassword,
  deleteUser,
  disableUser,
  enableUser
} from '@/api/system'
import { exportExecl } from '@/utils/export.js'
import { treeData } from '@/utils'
import { mapGetters } from 'vuex'
const defaultUser = {
  userId: '',
  departmentId: '', // 部门id
  departmentName: '',
  username: '',
  password: '',
  mail: '',
  status: false, // 状态
  receiveNotifications: false, // 是否接受通知
  roleList: []
}
export default {
  data() {
    const validateEmail = (rule, value, callback) => {
      if (value === '') {
        callback(new Error('请输入邮箱'))
      } else {
        const reg = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/
        if (!reg.test(value)) {
          callback(new Error('请输入有效的邮箱地址'))
        } else {
          callback()
        }
      }
    }

    const validatePass = (rule, value, callback) => {
      if (value === '') {
        callback(new Error('请输入密码'))
      } else {
        if (this.user.checkPassword !== '') {
          this.$refs.userForm.validateField('checkPassword')
        }
        callback()
      }
    }
    return {
      search: null,
      user: Object.assign({}, defaultUser),
      departmentId: '',
      departmentName: '',
      parentId: '',
      dialogType: '添加',
      departmentTree: [],
      roleList: [],
      filterText: '',
      loadingTree: false,
      loading: false,
      tableData: [],
      currentPage: 1,
      pageSize: 10,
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
        departmentName: [
          { required: true, message: '部门不能为空', trigger: 'blur' }
        ],
        username: [
          { required: true, message: '请输入用户名称', trigger: 'blur' }
        ],
        password: [
          { required: true, validator: validatePass, trigger: 'blur' },
          {
            // 插入正则验证：大小写、数字、至少8位、不常用字符
            pattern:
              /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[$@#!%^*?&+-])[A-Za-z\d$@#!%^*?&+-]{8,}/,
            message: '密码应当至少8位且含有数字、大小写字母及特殊字符'
          }
        ],
        roleList: [
          { required: true, message: '请选择角色', trigger: 'change' }
        ],
        mail: [
          { validator: validateEmail, required: true, type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
        ],
      }
    }
  },

  computed: {
    ...mapGetters(['lan'])
  },

  watch: {
    filterText(val) {
      this.$refs.tree.filter(val)
    }
  },
  mounted() {
    this.initAll()
  },
  methods: {
    exportData(){
			exportExecl(
        {
					departmentId: this.departmentId,
					search: this.search
				},
        `/system/user/user/exportUserData`,
        `用户列表`,
        'get'
      )
		},

    handleCurrentChange(currentPage) {
      this.currentPage = currentPage
    },
    initAll() {
      this.loadingTree = true
      Promise.all([GetDepartmentTree({}), getRoleList({})])
        .then(([one, two]) => {
          // 获取部门列表
          this.departmentTree = treeData(
            one.data,
            'departmentId',
            'parentId',
            'children'
          )
          this.$refs.tree.setCurrentKey(this.departmentTree[0].departmentId)
          this.getCurrentNode(this.departmentTree[0])

          this.loadingTree = false
          // 获取角色列表
          this.roleList = two.data.records
        })
        .catch(err => {
          console.log(err)
        })
    },
    filterNode(value, data) {
      if (!value) return true
      return data.name.indexOf(value) !== -1
    },
    GetDepartmentTree() {
      this.loadingTree = true
      GetDepartmentTree({})
        .then(response => {
          this.departmentTree = treeData(
            response.data,
            'departmentId',
            'parentId',
            'children'
          )
        })
        .finally(() => {
          this.loadingTree = false
        })
    },
    handleAddUser() {
      if (this.departmentId === '') {
        return this.$message.warning('请先选中左侧部门')
      }
      if (this.$refs['userForm'] !== undefined) {
        this.$refs['userForm'].resetFields()
      }
      this.user = Object.assign({}, defaultUser)
      this.user.departmentId = this.departmentId
      this.user.departmentName = this.departmentName
      this.dialogType = '添加'
      this.dialogVisible = true
    },
    async handleUpdateUser(scope) {
      if (this.$refs['userForm'] !== undefined) {
        this.$refs['userForm'].resetFields()
      }
      this.user = Object.assign({}, defaultUser)
      this.dialogType = '编辑'
      // 展示可编辑数据
      this.user.departmentId = this.departmentId
      this.user.departmentName = this.departmentName
      this.user.userId = scope.userId
      this.user.username = scope.username
      this.user.password = scope.password
      this.user.mail = scope.mail
      this.user.status = scope.status
      this.user.receiveNotifications = scope.receiveNotifications
      this.dialogVisible = true
      const { data } = await getUserInfo({ userId: scope.userId })
      this.user.roleList = this.toList(data.roleList)
    },
    confirmUser(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          const isEdit = this.dialogType === '编辑'
          let params = {
            userId: this.user.userId,
            departmentVo: {
              // 部门id
              departmentId: this.departmentId
            },
            username: this.user.username,
            mail: this.user.mail,
            status: this.user.status, // 状态
            receiveNotifications: this.user.receiveNotifications, // 是否接受通知
            roleList: this.formatList(this.user.roleList)
          }
          if (isEdit) {
            params.password = this.user.password
          } else {
            params.password = this.$md5(this.user.password)
          }
          if (isEdit) {
            await updateUser(params) // 编辑用户
          } else {
            delete params.userId
            await addUser(params) // 添加用户
          }
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          // 获取用户列表
          this.getUserList()
        } else {
          return false
        }
      })
    },
    getCurrentNode(node) {
      this.departmentName = node.name
      this.departmentId = node.departmentId
      // 获取用户列表
      this.getUserList()
    },
    getUserList() {
      this.loading = true
      const datas = {
        deptId: this.departmentId,
        search: this.search,
      }
      getUserInfoByDptId(datas)
        .then(res => {
          this.tableData = res.data
          this.loading = false
        })
        .catch(err => {
          console.log(err)
        })
    },
    handleReset() {
      if (this.multipleSelection.length === 0) {
        return this.$message.warning('请选择表格中用户')
      }
      this.$confirm('是否重置密码？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
        .then(async() => {
          const ids = this.multipleSelection.toString()
          await resetPassword({ ids: ids })
          this.$message({
            type: 'success',
            message: '重置密码成功'
          })
          // 获取用户列表
          this.getUserList()
        })
        .catch(err => {
          console.log(err)
        })
    },
    handleDelete(scope) {
      this.$confirm('是否删除该用户？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
        .then(async() => {
          await deleteUser({ userId: scope.userId })
          this.$message({
            type: 'success',
            message: '删除成功'
          })
          // 获取用户列表
          this.getUserList()
        })
        .catch(err => {
          console.log(err)
        })
    },
    async handleDisable() {
      if (this.multipleSelection.length === 0) {
        return this.$message.warning('请选择表格中用户')
      }
      const ids = this.multipleSelection.toString()
      await disableUser(
        {
          ids: ids,
          userId: localStorage.getItem('userId')
        }
      )
      this.$message({
        type: 'success',
        message: '冻结成功'
      })
      // 获取用户列表
      this.getUserList()
    },
    async handleEnable() {
      if (this.multipleSelection.length === 0) {
        return this.$message.warning('请选择表格中用户')
      }
      const ids = this.multipleSelection.toString()
      await enableUser({ ids: ids })
      this.$message({
        type: 'success',
        message: '解冻成功'
      })
      // 获取用户列表
      this.getUserList()
    },
    handleSelectionChange(val) {
      const arr = []
      val.forEach(element => {
        arr.push(element.userId)
      })
      this.multipleSelection = arr
    },
    formatList(tree) {
      let list = [] // 结果lsit
      for (const i in tree) {
        list.push({ roleId: tree[i] })
      }
      return list
    },
    toList(tree) {
      let list = [] // 结果lsit
      for (const i in tree) {
        list.push(tree[i].roleId)
      }
      return list
    },
    formatDisplay(row, column, cellValue, index) {
      let result
      switch (row[column.property]) {
        case false:
          result = '禁用'
          break
        case true:
          result = '启用'
          break
        case '':
          result = '无'
      }
      return result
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
