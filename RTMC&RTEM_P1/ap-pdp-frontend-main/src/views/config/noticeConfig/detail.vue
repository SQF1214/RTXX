<template>
  <div class="xiot-container">
    <div class="back">
      <el-button icon="el-icon-back" @click="back">返回</el-button>
      <h3>{{ name }}</h3>
    </div>
    <el-card>
      <div class="filter-container">
        <el-input
          v-model="search.search"
          placeholder="输入关键字搜索"
          suffix-icon="el-icon-search"
          @change="handleSearch"
        />
        <div class="right-button" style="margin-left: 10px">
          <el-button type="primary" @click="handleAdd">添加</el-button>
        </div>
      </div>
      <el-row>
        <el-col :span="24">
          <el-table
            v-loading="loading"
            :data="tableData"
          >
            <el-table-column prop="noticeConfigurationDetailsId" label="编号" />
            <el-table-column prop="noticeConfigurationDetailsName" label="子策略名称" />
            <el-table-column prop="noticeConfigurationDetailsLevel" label="报警等级要求">
               <template slot-scope="scope">
                <span :class="scope.row.noticeConfigurationDetailsLevel==1?'levelBox1':(scope.row.noticeConfigurationDetailsLevel==2?'levelBox2':'')">{{ scope.row.noticeConfigurationDetailsLevel==1?'一般':(scope.row.noticeConfigurationDetailsLevel==2?'严重':'') }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="noticeConfigurationDetailsDuration" label="时间要求">
              <template slot-scope="scope">
                <span>{{ scope.row.noticeConfigurationDetailsDuration==0?'立即':(scope.row.noticeConfigurationDetailsDuration + '分钟') }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="noticeConfigurationDetailsRoles" label="角色范围" width="200" />
            <el-table-column prop="createTime" label="创建时间" />
            <el-table-column fixed="right" label="操作" width="150">
              <template slot-scope="scope">
                 <el-button
                  type="text"
                  @click="handleEdit(scope.row)"
                >修改</el-button>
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
      <el-dialog
        :title="dialogType + '策略'"
        :visible.sync="dialogVisible"
        width="600px"
      >
        <el-form
          ref="form"
          label-width="150px"
          :model="form"
          :rules="rules"
        >
          <el-form-item label="子策略名称" prop="noticeConfigurationDetailsName">
					  <el-input v-model="form.noticeConfigurationDetailsName" placeholder="请输入子策略名称" type="input" />
				  </el-form-item>
          <el-form-item label="报警等级" prop="noticeConfigurationDetailsLevel">
					  <el-select v-model="form.noticeConfigurationDetailsLevel" placeholder="请选择报警等级" style="width:100%">
              <el-option label="一般" value="1" />
              <el-option label="严重" value="2" />
            </el-select>
				  </el-form-item>
          <el-form-item label="时间要求" prop="noticeConfigurationDetailsDuration">
            <el-input v-model.number="form.noticeConfigurationDetailsDuration" placeholder="请输入时间要求" type="number" @input="form.noticeConfigurationDetailsDuration = validateNumber0($event)">
              <template #suffix>
                <span>分钟</span>
              </template>
					  </el-input>
				  </el-form-item>
          <el-form-item label="角色范围" prop="noticeConfigurationDetailsRoles">
					  <el-select
              v-model="form.noticeConfigurationDetailsRoles"
              multiple
              placeholder="请选择角色"
              style="width: 100%;"
            >
              <el-option
                v-for="item in roleList"
                :key="item.roleId"
                :label="item.name"
                :value="item.name"
              />
            </el-select>
				  </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="confirmForm('form')"
          >确 定</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import axios from 'axios'
import { getRoleList } from '@/api/system'
import { validateNumber0 } from '@/utils/validate'
import { getNoticeDetailPage, addNoticeDetail, updateNoticeDetail, delNoticeDetail } from '@/api/alert/alertConfig'
const defaultForm = {
  noticeConfigurationDetailsId: '',
  noticeConfigurationDetailsName: '',
  noticeConfigurationDetailsLevel: '',
  noticeConfigurationDetailsDuration: '',
  noticeConfigurationDetailsRoles: ''
}
import { getToken } from '@/utils/auth'
export default {
  data() {
    return {
      validateNumber0: validateNumber0,
      name: '',
      search: {
        search: '',
      },
      form: Object.assign({}, defaultForm),
      loading: false,
      dialogVisible: false,
      dialogType: '添加',
      tableData: [],
      rules: {
        noticeConfigurationDetailsName: [{ required: true, message: '请输入子策略名称', trigger: 'blur' }],
        noticeConfigurationDetailsLevel: [{ required: true, message: '请选择报警等级', trigger: 'change' }],
        noticeConfigurationDetailsDuration: [{ required: true, message: '请输入时间要求', trigger: 'change' }],
        noticeConfigurationDetailsRoles: [{ required: true, message: '请选择角色范围', trigger: 'change' }]
      },
      dictType: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      roleList: []
    }
  },
  mounted() {
    this.name = this.$route.query.name
    this.initAll()
  },
  methods: {
    back(){
      this.$router.push('/config/noticeConfig')
    },

    changeType(type){
      if(this.search.noticeConfigurationType === type){
        this.search.noticeConfigurationType = null
      }else{
         this.search.noticeConfigurationType = type
      }
      this.handleSearch()
    },

    handleSearch(){
      this.currentPage = 1
      this.getNoticeList()
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.getNoticeList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getNoticeList()
    },
    initAll() {
      this.loading = true
      Promise.all([getNoticeDetailPage({
        current: this.currentPage,
        size: this.pageSize,
        noticeConfigurationId: this.$route.query.id
      }), getRoleList({})])
        .then(([one, two]) => {
          this.loading = false
          // 获取字典列表
          this.tableData = one.data.records
          this.total = one.data.total
          this.roleList = two.data.records
        })
        .catch(err => {
          console.log(err)
        })
    },

    getNoticeList() {
      this.loading = true
      getNoticeDetailPage({
        current: this.currentPage,
        size: this.pageSize,
        ...this.search,
        noticeConfigurationId: this.$route.query.id
      })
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

    handleEdit(row) {
      if (this.$refs['form'] !== undefined) {
        this.$refs['form'].resetFields()
      }
      this.form = row
      this.form.noticeConfigurationDetailsRoles = this.form.noticeConfigurationDetailsRoles.split(',')
      this.dialogType = '编辑'
      this.dialogVisible = true
    },

    confirmForm(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          this.form.noticeConfigurationId = this.$route.query.id
          if(this.form.noticeConfigurationDetailsRoles){
            this.form.noticeConfigurationDetailsRoles = this.form.noticeConfigurationDetailsRoles.join(',')
          }
          if(this.form.noticeConfigurationDetailsId){
            await updateNoticeDetail(this.form)
          }else{
            await addNoticeDetail(this.form)
          }
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          this.getNoticeList()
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
        delNoticeDetail({
          noticeConfigurationDetailsId: row.noticeConfigurationDetailsId
        }).then(res=>{
          this.$message({
            type: 'success',
            message: `删除成功`
          })
          this.getNoticeList()
        })
      })
    },
  }
}
</script>
<style lang="scss" scoped>
.back{
  display: flex;
  align-items: between;
  justify-content: left;
  margin-bottom: 10px;
  h3{
    margin: 5px 10px;
    color: #666666;
  }
}

.levelBox1,
.levelBox2 {
  width: 62px;
  height: 34px;
  font-weight: 500;
  border-radius: 10px;
  background: rgba(246, 134, 33, 0.2);
  color: #f68621;
  display: flex;
  align-items: center;
  justify-content: center;
}
.levelBox2 {
  background: rgba(220, 54, 46, 0.2);
  color: #dc362e;
}
</style>
