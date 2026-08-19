<template>
  <div class="xiot-container">
    <el-card>
      <div class="filter-container">
        <el-input
          v-model="keyword"
          placeholder="输入用户组名称搜索"
          suffix-icon="el-icon-search"
          @change="search"
        />
        <div class="right-button">
          <el-button
            type="primary"
            @click="handleOp('新建')"
          >新建用户组</el-button>
        </div>
      </div>
      <el-row>
        <el-col :span="24">
          <el-table v-loading="loading" :data="tableData">
            <el-table-column prop="name" label="用户组名称" />
            <el-table-column prop="remark" label="用户组说明" />
            <el-table-column
              prop="createTime"
              label="创建时间"
              :formatter="$formatDate"
            />
            <el-table-column
              prop="updateTime"
              label="更新时间"
              :formatter="$formatDate"
            />
            <el-table-column fixed="right" label="操作" width="150">
              <template slot-scope="scope">
                <el-button
                  type="text"
                  @click="handleCheck(scope.row)"
                >查看</el-button>
                <el-button
                  type="text"
                  @click="handleOp(scope.row)"
                >编辑</el-button>
                <el-button
                  type="text"
                  @click="batchDeletion(scope.row)"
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
      <el-dialog
        :title="dialogType + '用户组'"
        :visible.sync="dialogVisible"
        width="600px"
      >
        <el-form
          ref="groupForm"
          label-width="100px"
          :model="userGroup"
          :rules="rules"
        >
          <el-form-item label="用户组名称" prop="name">
            <el-input
              v-model.trim="userGroup.name"
              placeholder="请输入用户组名称"
            />
          </el-form-item>
          <el-form-item label="备注">
            <el-input
              v-model="userGroup.remark"
              :autosize="{ minRows: 2, maxRows: 4 }"
              type="textarea"
              placeholder="请输入备注"
            />
          </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="confirmAdd('groupForm')"
          >确 定</el-button>
        </span>
      </el-dialog>
      <el-dialog title="查看用户组" :visible.sync="dialogUser" width="700px">
        <el-tabs v-model="activeName" @tab-click="tabClick">
          <el-tab-pane label="用户" name="user">
            <div class="filter-container">
              <el-input
                v-model="userKeyword"
                placeholder="输入用户名称搜索"
                suffix-icon="el-icon-search"
                @change="searchUser"
              />
              <div class="right-button">
                <el-button
                  type="primary"
                  @click="openInnerDialogUser"
                >添加用户进该组</el-button>
                <el-button
                  type="danger"
                  @click="deleteUser"
                >删除用户</el-button>
              </div>
            </div>
            <el-table
              v-loading="userLoading"
              :data="userTableData"
              @selection-change="handleSelectionChangeUser"
            >
              <el-table-column type="selection" width="55" />
              <el-table-column prop="username" label="姓名" />
              <el-table-column prop="mobile" label="手机" />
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
                    @click="deleteItem(scope.row)"
                  >删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination
              :current-page.sync="userCurrentPage"
              layout="total, prev, pager, next"
              :total="userTotal"
              @size-change="userHandleSizeChange"
              @current-change="userHandleCurrentChange"
            />
          </el-tab-pane>
        </el-tabs>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogUser = false">取 消</el-button>
        </span>
        <el-dialog
          title="选择用户"
          :visible.sync="innerDialogUser"
          width="600px"
          append-to-body
        >
          <el-form
            ref="userForm"
            label-width="100px"
            :model="userForm"
            :rules="rules"
          >
            <el-form-item label="用户">
              <el-select
                v-model="userForm.userIds"
                multiple
                placeholder="请选择用户"
                style="width: 95%"
              >
                <el-option
                  v-for="children in allUsers"
                  :key="children.userId"
                  :label="children.username"
                  :value="children.userId"
                />
              </el-select>
            </el-form-item>
          </el-form>
          <span slot="footer" class="dialog-footer">
            <el-button @click="innerDialogUser = false">取 消</el-button>
            <el-button
              v-repeatClick
              type="primary"
              @click="confirmAddUser('userForm')"
            >确 定</el-button>
          </span>
        </el-dialog>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import {
  getAllUser,
  getUserGroup,
  addUserGroup,
  updateUserGroup,
  deleteUserGroup,
  getUserFromGroup,
  addUserToGroup,
  deleteUserFromGroup,
  getDevFromGroup,
  deleteDevFromGroup
} from '@/api/system'
const defaultGroup = {
  id: '',
  createBy: '',
  name: '',
  remark: ''
}
const defaultUser = {
  userIds: []
}

export default {
  data() {
    return {
      userGroup: Object.assign({}, defaultGroup),
      userForm: Object.assign({}, defaultUser),
      activeName: 'user',
      groupId: '',
      loading: false,
      userLoading: false,
      devLoading: false,
      keyword: '',
      userKeyword: '',
      devKeyword: '',
      dialogVisible: false,
      dialogUser: false,
      innerDialogUser: false,
      dialogType: '新建',
      multipleUser: [],
      multipleDev: [],
      tableData: [],
      userTableData: [],
      devTableData: [],
      allUsers: [],
      prodTypeList: [],
      prodList: [],
      devList: [],
      rules: {
        name: [
          { required: true, message: '请输入用户组名称', trigger: 'blur' }
        ],
        userIds: [{ required: true, message: '请选择用户', trigger: 'change' }],
        prodTypeId: [
          { required: true, message: '请选择产品品类', trigger: 'change' }
        ],
        prodId: [{ required: true, message: '请选择产品', trigger: 'change' }],
        devId: [{ required: true, message: '请选择设备', trigger: 'blur' }]
      },
      currentPage: 1,
      pageSize: 10,
      pages: 0,
      userCurrentPage: 1,
      userPageSize: 10,
      devCurrentPage: 1,
      devPageSize: 10,
      total: 0,
      userTotal: 0,
      devTotal: 0
    }
  },
  mounted() {
    this.getUserGroup()
  },
  methods: {
    handleSizeChange(val) {
      this.pageSize = val
      this.getUserGroup()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getUserGroup()
    },
    userHandleSizeChange(val) {
      this.userPageSize = val
      this.getUserFromGroup(this.groupId)
    },
    userHandleCurrentChange(val) {
      this.userCurrentPage = val
      this.getUserFromGroup(this.groupId)
    },
    devHandleSizeChange(val) {
      this.devPageSize = val
      this.getDevFromGroup(this.groupId)
    },
    devHandleCurrentChange(val) {
      this.devCurrentPage = val
      this.getDevFromGroup(this.groupId)
    },
    handleSelectionChangeUser(val) {
      const arr = []
      val.forEach((element) => {
        arr.push(element.userId)
      })
      this.multipleUser = arr
    },
    handleSelectionChangeDev(val) {
      const arr = []
      val.forEach((element) => {
        arr.push(element.devId)
      })
      this.multipleDev = arr
    },
    search() {
      this.getUserGroup()
    },
    searchUser() {
      this.getUserFromGroup(this.groupId)
    },
    searchDev() {
      this.getDevFromGroup(this.groupId)
    },
    tabClick(tab, event) {
      if (tab.name === 'device') {
        this.getDevFromGroup(this.groupId)
      } else {
        this.getUserFromGroup(this.groupId)
      }
    },

    // 获取用户组列表
    async getUserGroup() {
      this.loading = true
      const params = {
        userId: localStorage.getItem('userId'),
        keyword: this.keyword ? this.keyword : '',
        current: this.currentPage,
        size: this.pageSize
      }
      const { data } = await getUserGroup(params)
      this.tableData = data.records
      this.total = data.total
      this.pages = data.pages
      this.loading = false
    },
    handleOp(opName) {
      if (this.$refs['groupForm'] !== undefined) {
        this.$refs['groupForm'].resetFields()
      }
      this.userGroup = Object.assign({}, defaultGroup)
      if (opName === '新建') {
        this.dialogType = opName
      } else {
        this.dialogType = '编辑'
        this.userGroup.id = opName.id
        this.userGroup.name = opName.name
        this.userGroup.remark = opName.remark
        // 获取创建人信息
        this.userGroup.createBy = opName.createBy
      }
      this.dialogVisible = true
    },
    confirmAdd(formName) {
      this.$refs[formName].validate(async(valid) => {
        if (valid) {
          const isAdd = this.dialogType === '新建'
          if (isAdd) {
            const params = {
              createBy: Number(localStorage.getItem('userId')),
              name: this.userGroup.name,
              remark: this.userGroup.remark
            }
            await addUserGroup(params)
          } else {
            const params = {
              id: this.userGroup.id,
              createBy: this.userGroup.createBy,
              name: this.userGroup.name,
              remark: this.userGroup.remark
            }
            await updateUserGroup(params)
          }
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          // 获取用户组列表
          this.getUserGroup()
        } else {
          return false
        }
      })
    },
    // 获取用户组下的用户
    async getUserFromGroup(groupId) {
      this.userLoading = true
      const params = {
        groupId: groupId,
        keyword: this.userKeyword ? this.userKeyword : '',
        current: this.userCurrentPage,
        size: this.userPageSize
      }
      const { data } = await getUserFromGroup(params)
      this.userTableData = data.records
      this.userTotal = data.total
      this.userLoading = false
    },
    // 获取用户组下的设备
    async getDevFromGroup(groupId) {
      this.devLoading = true
      const params = {
        groupId: groupId,
        keyword: this.devKeyword ? this.devKeyword : '',
        current: this.devCurrentPage,
        size: this.devPageSize
      }
      const { data } = await getDevFromGroup(params)
      this.devTableData = data.records
      this.devTotal = data.total
      this.devLoading = false
    },

    // 查看用户组
    async handleCheck(scope) {
      this.groupId = scope.id
      // 获取用户组下的用户和设备
      if (this.activeName === 'user') {
        this.getUserFromGroup(scope.id)
      } else {
        this.getDevFromGroup(scope.id)
      }
      this.dialogUser = true
    },
    confirmAddUser(formName) {
      this.$refs[formName].validate(async(valid) => {
        if (valid) {
          const params = {
            userIds: this.userForm.userIds.toString(),
            groupId: this.groupId
          }
          await addUserToGroup(params)
          this.innerDialogUser = false
          this.$message({
            type: 'success',
            message: '添加用户成功'
          })
          // 获取用户组下的用户
          this.getUserFromGroup(this.groupId)
        } else {
          return false
        }
      })
    },
    // 确认删除用户组
    batchDeletion(scope) {
      this.$confirm('是否删除该用户组？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        deleteUserGroup({ id: scope.id })
          .then((res) => {
            this.$message({
              type: 'success',
              message: '删除成功!'
            })
            const totalPage = Math.ceil((this.total - 1) / this.pageSize) // 总页数
            this.currentPage =
              this.currentPage > totalPage ? totalPage : this.currentPage
            this.currentPage = this.currentPage < 1 ? 1 : this.currentPage
            // 重新获取用户组
            this.getUserGroup()
          })
          .catch((err) => {
            console.log(err)
          })
      })
    },
    async openInnerDialogUser() {
      const { data } = await getAllUser()
      this.userForm.userIds = this.userTableData.map((data) => {
        return data.userId
      })
      this.allUsers = data
      this.innerDialogUser = true
    },
    // 删除单个设备从分组
    deleteItemDev(row) {
      const ids = []
      ids.push(row.devId)
      this.confirmDeletionDev(ids)
    },
    // 批量删除设备从分组
    deleteDev() {
      if (this.multipleDev.length === 0) {
        return this.$message.warning('请选择要删除的设备！')
      }
      this.confirmDeletionDev(this.multipleDev)
    },
    // 确认删除设备
    confirmDeletionDev(ids) {
      let confirm = ''
      let delTotal = 0
      if (ids.length > 1) {
        confirm = '是否批量删除设备？'
        delTotal = ids.length
      } else {
        confirm = '是否删除该设备？'
        delTotal = 1
      }
      const devIds = ids.toString()
      this.$confirm(confirm, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const params = {
          devIds: devIds,
          groupId: this.groupId
        }
        deleteDevFromGroup(params)
          .then((res) => {
            this.$message({
              type: 'success',
              message: '删除成功!'
            })
            const totalPage = Math.ceil(
              (this.devTotal - delTotal) / this.devPageSize
            ) // 总页数
            this.devCurrentPage =
              this.devCurrentPage > totalPage ? totalPage : this.devCurrentPage
            this.devCurrentPage =
              this.devCurrentPage < 1 ? 1 : this.devCurrentPage
            // 获取组下设备
            this.getDevFromGroup(this.groupId)
          })
          .catch((err) => {
            console.log(err)
          })
      })
    },
    // 删除单个用户从分组
    deleteItem(row) {
      const ids = []
      ids.push(row.userId)
      this.confirmDeletion(ids)
    },
    // 批量删除用户从分组
    deleteUser() {
      if (this.multipleUser.length === 0) {
        return this.$message.warning('请选择要删除的用户！')
      }
      this.confirmDeletion(this.multipleUser)
    },
    // 确认删除
    confirmDeletion(ids) {
      let confirm = ''
      let delTotal = 0
      if (ids.length > 1) {
        confirm = '是否批量删除用户？'
        delTotal = ids.length
      } else {
        confirm = '是否删除该用户？'
        delTotal = 1
      }
      const userIds = ids.toString()
      this.$confirm(confirm, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const params = {
          userIds: userIds,
          groupId: this.groupId
        }
        deleteUserFromGroup(params)
          .then((res) => {
            this.$message({
              type: 'success',
              message: '删除成功!'
            })
            const totalPage = Math.ceil(
              (this.userTotal - delTotal) / this.userPageSize
            ) // 总页数
            this.userCurrentPage =
              this.userCurrentPage > totalPage
                ? totalPage
                : this.userCurrentPage
            this.userCurrentPage =
              this.userCurrentPage < 1 ? 1 : this.userCurrentPage
            // 获取用户组下的用户
            this.getUserFromGroup(this.groupId)
          })
          .catch((err) => {
            console.log(err)
          })
      })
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
