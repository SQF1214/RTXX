<template>
  <div class="xiot-container">
    <el-card>
      <div class="filter-container">
        <div class="alert-tabs">
          <div
            class="alert-tab"
            :class="{ active: search.noticeConfigurationType === 'RTMC' }"
            @click="changeType('RTMC')"
          >
            RTMC
          </div>
          <div
            class="alert-tab"
            :class="{ active: search.noticeConfigurationType === 'RTEM' }"
            @click="changeType('RTEM')"
          >
            RTEM
          </div>
        </div>
        <el-input
          v-model="search.search"
          placeholder="输入关键字搜索"
          suffix-icon="el-icon-search"
          @change="handleSearch"
        />
        <div class="right-button" style="margin-left: 10px">
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="handleAdd">添加</el-button>
        </div>
      </div>
      <el-row>
        <el-col :span="24">
          <el-table
            v-loading="loading"
            :data="tableData"
          >
            <el-table-column prop="noticeConfigurationId" label="编号" />
            <el-table-column prop="noticeConfigurationName" label="策略名称" />
            <el-table-column prop="noticeConfigurationType" label="策略类型" />
            <el-table-column prop="noticeConfigurationDescription" label="策略说明" />
            <el-table-column prop="createTime" label="创建时间" />
            <el-table-column fixed="right" label="操作" width="180">
              <template slot-scope="scope">
                 <el-button
                  type="text"
                  @click="toDetail(scope.row)"
                >详情</el-button>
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
          <el-form-item label="策略名称" prop="noticeConfigurationName">
					  <el-input v-model="form.noticeConfigurationName" placeholder="请输入策略名称" type="input" />
				  </el-form-item>
          <el-form-item label="策略类型" prop="noticeConfigurationType">
					  <el-select v-model="form.noticeConfigurationType" placeholder="请选择策略类型" style="width:100%">
              <el-option label="RTMC" value="rtmc" />
              <el-option label="RTEM" value="rtem" />
            </el-select>
				  </el-form-item>
          <el-form-item label="策略说明" prop="noticeConfigurationDescription">
					  <el-input v-model="form.noticeConfigurationDescription" placeholder="请输入策略说明" type="input" />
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
import { getNoticePage, addNotice, updateNotice, delNotice } from '@/api/alert/alertConfig'
const defaultForm = {
  noticeConfigurationId: '',
  noticeConfigurationName: '',
  noticeConfigurationType: '',
  noticeConfigurationDescription: ''
}
import { getToken } from '@/utils/auth'
export default {
  data() {
    return {
      search: {
        search: '',
        noticeConfigurationType: ''
      },
      form: Object.assign({}, defaultForm),
      loading: false,
      dialogVisible: false,
      dialogType: '添加',
      tableData: [],
      rules: {
        noticeConfigurationName: [{ required: true, message: '请输入策略名称', trigger: 'blur' }],
        noticeConfigurationType: [{ required: true, message: '请选择策略类型', trigger: 'change' }]
      },
      currentPage: 1,
      pageSize: 10,
      total: 0,
      oldData: {},
    }
  },
  mounted() {
    this.initAll()
    this.uploadHeader = {
			Authorization: 'Bearer ' + getToken(),
		}
  },
  methods: {

    toDetail(row){
      this.$router.push(`/config/noticeConfig/detail?id=${row.noticeConfigurationId}&name=${row.noticeConfigurationName}`)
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

    reset(){
      this.search = {
        search: '',
        noticeConfigurationType: ''
      }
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
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      Promise.all([getNoticePage({
        current: this.currentPage,
        size: this.pageSize
      })])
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

    getNoticeList() {
      this.loading = true
      getNoticePage({
        current: this.currentPage,
        size: this.pageSize,
        ...this.search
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
      this.oldData = JSON.parse(JSON.stringify(row))
      this.form = row
      this.dialogType = '编辑'
      this.dialogVisible = true
    },

    confirmForm(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          if(this.form.noticeConfigurationId){
            await updateNotice(this.oldData, this.form)
          }else{
            await addNotice(this.form)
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
      this.oldData = JSON.parse(JSON.stringify(row))
      this.$confirm('是否删除该条数据？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => { 
        delNotice(this.oldData, {
          noticeConfigurationId: row.noticeConfigurationId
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
.filter-container{
  display: flex;
}

.alert-tabs {
  width: 200px;
  display: flex;
  border: 1px solid #d9d9d9;
  margin-right: 10px;
  border-radius: 8px;
  overflow: hidden; // 防止圆角内溢出
}

.alert-tab {
  flex: 1; // 自动均分父容器宽度
  text-align: center;
  padding: 4px 0;
  cursor: pointer;
  font-size: 16px;
  font-weight: 400;
  color: #999;
  line-height: 1.5;
  position: relative;
  background: #FFF;

  & + .alert-tab {
    border-left: 1px solid #d9d9d9;
  }

  &.active {
    background: #edf4ff;
    color: #004ea8;
    font-weight: 600;
  }
}
</style>
