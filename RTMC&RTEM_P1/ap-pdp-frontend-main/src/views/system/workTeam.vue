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
          >
            <el-table-column prop="id" label="编号" />
            <el-table-column prop="teamName" label="班组名称" />
            <el-table-column prop="createTime" label="创建时间" />
            <el-table-column fixed="right" label="操作" width="260">
              <template slot-scope="scope">
                <el-button
                  type="text"
                  @click="userEdit(scope.row)"
                >用户管理</el-button>
                <el-button
                  type="text"
                  @click="updateItem(scope.row)"
                >编辑</el-button>
                <el-button
                  type="text"
                  @click="deleteTeam(scope.row)"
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
        :title="dialogType + '班组'"
        :visible.sync="dialogVisible"
        width="600px"
      >
        <el-form
          ref="form"
          label-width="150px"
          :model="form"
          :rules="rules"
        >
          <el-form-item label="班组名称" prop="teamName">
					  <el-input v-model="form.teamName" placeholder="请输入班组名称" type="input" />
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

      <el-dialog title="查看班组" :visible.sync="dialogUser" width="700px">
        <div class="filter-container">
          <div class="right-button">
            <el-button
              type="primary"
              @click="openInnerDialogUser"
            >添加用户进该组</el-button>
          </div>
        </div>
        <el-table
          :data="userTableData"
        >
          <el-table-column prop="teamName" label="班组" />
          <el-table-column prop="userName" label="用户名">
            <template slot-scope="scope">
              <span>{{ scope.row.userName.split('@')[0] }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="isAdmin" label="是否班组长">
            <template slot-scope="scope">
              <span v-if="scope.row.isAdmin == 1">是</span>
              <span v-else>否</span>
            </template>
          </el-table-column>
          <el-table-column fixed="right" label="操作" width="200">
            <template slot-scope="scope">
              <el-button
                type="text"
                v-if="scope.row.isAdmin != 1"
                @click="setAdmin(scope.row)"
              >设为班组长</el-button>
              <el-button
                type="text"
                @click="deleteUser(scope.row)"
              >删除</el-button>
            </template>
          </el-table-column>
        </el-table>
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
            :rules="userRules"
          >
            <el-form-item label="用户" prop="userId">
              <el-select
                v-model="userForm.userId"
                placeholder="请选择用户"
                style="width: 95%"
              >
                <el-option
                  v-for="children in userList"
                  :key="children.userId"
                  :label="children.username"
                  :value="children.userId"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-checkbox v-model="userForm.isAdmin" :true-label="1" :false-label="0">是否班组长</el-checkbox>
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
  getWorkTeamPage, 
  addWorkTeam, 
  deleteWorkTeam, 
  getUserInfoByDptId,
  getTeamUser,
  setTeamAdmin,
  deleteTeamUser,
  addUserToTeam
} from '@/api/system'
const defaultForm = {
  id: '',
  teamName: '',
  userId: ''
}
const defaultUserForm = {
  userId: '',
  isAdmin: 0
}
export default {
  data() {
    return {
      userForm: Object.assign({}, defaultUserForm),
      activeName: 'user',
      dialogUser: false,
      innerDialogUser: false,
      userTableData: [],
      form: Object.assign({}, defaultForm),
      loading: false,
      dialogVisible: false,
      dialogType: '添加',
      tableData: [],
      rules: {
        teamName: [{ required: true, message: '请输入班组名称', trigger: 'change' }]
      },
      userRules: {
        userId: [{ required: true, message: '请选择用户', trigger: 'change' }],
      },
      currentPage: 1,
      pageSize: 10,
      total: 0,
      userList: [],
      currentTeam: {}
    }
  },
  mounted() {
    this.initAll()
    this.getUserList()
  },
  methods: {

    // 用户管理
    userEdit(row){
      this.currentTeam = row
      this.dialogUser = true
      this.getCurrentTeamUser()
    },

    // 获取当前班组用户
    getCurrentTeamUser(){
      getTeamUser({
        current: 1,
        size: -1,
        teamId: this.currentTeam.id
      }).then(res=>{
        this.userTableData = res.data.records
      })
    },

    async openInnerDialogUser() {
      this.userForm = Object.assign({}, defaultUserForm)
      this.innerDialogUser = true
    },

    confirmAddUser(formName){
      this.$refs[formName].validate(async(valid) => {
        if (valid) {
          const params = {
            ...this.userForm,
            teamId: this.currentTeam.id
          }
          await addUserToTeam(params)
          this.innerDialogUser = false
          this.$message({
            type: 'success',
            message: '添加用户成功'
          })
          this.getCurrentTeamUser()
        } else {
          return false
        }
      })
    }, 

    // 设置班组长
    setAdmin(row){
      setTeamAdmin({
        teamId: row.teamId,
        userId: row.userId
      }).then(res=>{
        this.getCurrentTeamUser()
        this.$message.success('设置成功')
      })
    },

    // 删除用户
    deleteUser(row){
      this.$confirm(`是否删除该用户：${row.userName}？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => { 
        deleteTeamUser(row.id).then(res=>{
          this.$message({
            type: 'success',
            message: `删除成功`
          })
          this.getCurrentTeamUser()
        })
      })
    },

    getUserList(){
      getUserInfoByDptId({
        deptId: 1
      }).then(res=>{
        this.userList = this.filterUser(res.data)
      })
    },

    filterUser(list){
      let arr = []
      list.forEach(item => {
        if(item.roleList?.length>0){
          let hasSho = false
          item.roleList.forEach(roleItem => {
            if(roleItem.name.includes('rtmcsho')){
              hasSho = true
            }
          })
          if(hasSho){
            item.username = item.username.split('@')[0]
            arr.push(item)
          }
        }
      })
      return arr
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.getTeamList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getTeamList()
    },
    initAll() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      Promise.all([getWorkTeamPage(datas)])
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

    getTeamList() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      getWorkTeamPage(datas)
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

    updateItem(row){
      this.form = row
      this.dialogType = '编辑'
      this.dialogVisible = true
    },

    confirmDict(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          await addWorkTeam(this.form)
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          this.getTeamList()
        } else {
          return false
        }
      })
    },
    // 删除班组
    deleteTeam(row) {
      this.$confirm('是否删除该条数据？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => { 
        deleteWorkTeam(row.id).then(res=>{
          this.$message({
            type: 'success',
            message: `删除成功`
          })
          this.getTeamList()
        })
      })
    },
  }
}
</script>
<style scoped>
.active{
  color: rgb(13, 156, 13);
  font-size: 13px;
  font-weight: 800;
}
</style>
