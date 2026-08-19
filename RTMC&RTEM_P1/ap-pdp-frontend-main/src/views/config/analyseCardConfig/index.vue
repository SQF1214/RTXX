<template>
  <div class="xiot-container">
    <el-card>
      <div class="filter-container">
        <div class="alert-tabs">
          <div
            class="alert-tab"
            :class="{ active: search.module === 'rtmc' }"
            @click="changeType('rtmc')"
          >
            RTMC
          </div>
          <div
            class="alert-tab"
            :class="{ active: search.module === 'rtem' }"
            @click="changeType('rtem')"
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
            <el-table-column prop="favoriteNo" label="编号" width="50" />
             <el-table-column prop="module" label="所属域" width="100" />
            <el-table-column prop="name" label="名称" />
            <el-table-column prop="enName" label="名称(英文)" />
            <el-table-column prop="content" label="描述" />
            <el-table-column prop="enContent" label="描述(英文)" />
            <el-table-column prop="type" label="类型">
              <template slot-scope="scope">
                <span>{{ scope.row.type == '2' ? 'Grafana地址' : '路由地址' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="地址" width="200">
              <template slot-scope="scope">
                <span v-if="scope.row.type == '2'">
                  <span>中文地址：{{ scope.row.zhUrl }}</span><br />
                  <span>英文地址：{{ scope.row.enUrl }}</span>
                </span>
                 <span v-if="scope.row.type == '1'">
                  <span>{{ scope.row.path }}</span>
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="updateTime" label="更新时间" />
            <el-table-column fixed="right" label="操作" width="180">
              <template slot-scope="scope">
                 <!-- <el-button
                  type="text"
                  @click="toDetail(scope.row)"
                >详情</el-button> -->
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
        :title="dialogType + '卡片'"
        :visible.sync="dialogVisible"
        width="600px"
      >
        <el-form
          ref="form"
          label-width="150px"
          :model="form"
          :rules="rules"
        >
          <el-form-item label="所属域" prop="module">
					  <el-select v-model="form.module" placeholder="请选择所属域" style="width:100%">
              <el-option label="RTMC" value="rtmc" />
              <el-option label="RTEM" value="rtem" />
            </el-select>
				  </el-form-item>
          <el-form-item label="卡片编号" prop="favoriteNo">
					  <el-input v-model="form.favoriteNo" placeholder="请输入卡片编号" type="input" />
				  </el-form-item>
          <el-form-item label="卡片名称" prop="name">
					  <el-input v-model="form.name" placeholder="请输入卡片名称" type="input" />
				  </el-form-item>
          <el-form-item label="卡片名称(英文)" prop="enName">
					  <el-input v-model="form.enName" placeholder="请输入卡片名称(英文)" type="input" />
				  </el-form-item>
          <el-form-item label="卡片描述" prop="content">
					  <el-input v-model="form.content" placeholder="请输入卡片描述" type="textarea" />
				  </el-form-item>
            <el-form-item label="卡片描述(英文)" prop="enContent">
					  <el-input v-model="form.enContent" placeholder="请输入卡片描述(英文)" type="textarea" />
				  </el-form-item>
          <el-form-item label="类型" prop="type">
					  <el-select v-model="form.type" placeholder="请选择类型" style="width:100%">
              <el-option label="Grafana地址" value="2" />
              <el-option label="内置路由地址" value="1" />
            </el-select>
				  </el-form-item>
          <template v-if="form.type == 2">
            <el-form-item label="中文链接" prop="zhUrl">
              <el-input v-model="form.zhUrl" placeholder="请输入中文地址" type="input" />
            </el-form-item>
            <el-form-item label="英文链接" prop="enUrl">
              <el-input v-model="form.enUrl" placeholder="请输入英文地址" type="input" />
            </el-form-item>
          </template>
         
          <template v-else>
            <el-form-item label="路由地址" prop="path">
					    <el-input v-model="form.path" placeholder="请输入路由地址" type="input" />
				    </el-form-item>
          </template>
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
import { getAnalyseList, addOrUpdateAnalyse, delAnalyse } from '@/api/analyse'
const defaultForm = {
  id: null,
  favoriteNo: null,
  name: null,
  enName: null,
  content: null,
  enContent: null,
  type: '1',
  path: null,
  enUrl: null,
  zhUrl: null,
  module: "rtmc"
}
import { getToken } from '@/utils/auth'
export default {
  data() {
    return {
      search: {
        search: '',
        module: '',
        favoriteNo: null,
        current: 1,
        size: 10
      },
      form: Object.assign({}, defaultForm),
      loading: false,
      dialogVisible: false,
      dialogType: '添加',
      tableData: [],
      rules: {
        favoriteNo: [{ required: true, message: '请输入卡片编号', trigger: 'blur' }],
        name: [{ required: true, message: '请输入卡片名称', trigger: 'change' }],
        content: [{ required: true, message: '请输入卡片描述', trigger: 'change' }],
        enName: [{ required: true, message: '请输入卡片名称(英文)', trigger: 'change' }],
        enContent: [{ required: true, message: '请输入卡片描述(英文)', trigger: 'change' }],
        path: [{ required: true, message: '请输入路由地址', trigger: 'change' }],
        enUrl: [{ required: true, message: '请输入英文地址', trigger: 'change' }],
        zhUrl: [{ required: true, message: '请输入中文地址', trigger: 'change' }]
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

    changeType(type){
      if(this.search.module === type){
        this.search.module = null
      }else{
         this.search.module = type
      }
      this.handleSearch()
    },

    handleSearch(){
      this.currentPage = 1
      this.getAnalyseList()
    },

    reset(){
      this.search = {
        search: '',
        module: '',
      }
      this.currentPage = 1
      this.getAnalyseList()
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.getAnalyseList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getAnalyseList()
    },
    initAll() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      Promise.all([getAnalyseList(
        this.currentPage,
        this.pageSize,
        this.search
      )])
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

    getAnalyseList() {
      this.loading = true
      getAnalyseList(this.currentPage, this.pageSize, this.search)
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
          await addOrUpdateAnalyse(this.form)
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          this.getAnalyseList()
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
        delAnalyse(row.id).then(res=>{
          this.$message({
            type: 'success',
            message: `删除成功`
          })
          this.getAnalyseList()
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
