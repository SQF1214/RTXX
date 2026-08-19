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
          <el-button type="primary" @click="handleAdd">新建流程</el-button>
        </div>
      </div>
      <el-row>
        <el-col :span="24">
          <el-table v-loading="loading" :data="tableData">
            <el-table-column prop="id" label="流程ID" />
            <el-table-column prop="name" label="流程名称" />
            <el-table-column prop="userName" label="创建人" />
            <el-table-column
              prop="createTime"
              label="创建时间"
              :formatter="$formatDate"
            />
            <el-table-column fixed="right" label="操作" width="100">
              <template slot-scope="scope">
                <el-button
                  type="text"
                  @click="handleCheck(scope.row)"
                >查看</el-button>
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
        :title="dialogType === '新建' ? '新建流程' : '流程详情'"
        :visible.sync="dialogVisible"
        width="600px"
      >
        <el-form
          ref="nodeForm"
          label-width="100px"
          :model="node"
          :rules="rules"
        >
          <el-form-item label="基本信息" class="alignLeft" />
          <el-form-item label="流程名称" prop="name">
            <el-input
              v-model="node.name"
              style="width: 98%;"
              :disabled="dialogType === '查看' ? true : false"
            />
          </el-form-item>
          <template v-for="(item, index) in node.nodeList">
            <el-form-item
              :key="index"
              :label="setLabel(index)"
              class="alignLeft"
            >
              <el-button
                v-if="node.nodeList.length > 1 && dialogType === '新建'"
                type="text"
                @click="deleteNode(index)"
              >删除</el-button>
            </el-form-item>
            <div
              :key="index + '.item'"
              style="display:flex;justify-content:space-between"
            >
              <el-form-item
                label="节点名称"
                :prop="'nodeList.' + index + '.name'"
                :rules="{
                  required: true,
                  message: '节点名称不能为空',
                  trigger: 'blur'
                }"
              >
                <el-input
                  v-model="item.name"
                  style="width: 100%;"
                  :disabled="dialogType === '查看' ? true : false"
                />
              </el-form-item>
              <el-form-item
                label="节点审核人"
                :prop="'nodeList.' + index + '.userId'"
                :rules="{
                  required: true,
                  message: '节点审核人不能为空',
                  trigger: 'change'
                }"
              >
                <el-select
                  v-model="item.userId"
                  placeholder="请选择节点审核人"
                  style="width: 95%;"
                  :disabled="dialogType === '查看' ? true : false"
                >
                  <el-option
                    v-for="children in allUsers"
                    :key="children.userId"
                    :label="children.username"
                    :value="children.userId"
                  />
                </el-select>
              </el-form-item>
            </div>
          </template>
          <el-form-item label="">
            <el-button
              v-if="dialogType === '新建'"
              type="primary"
              plain
              @click="addNode"
            ><i class="el-icon-plus" />添加节点</el-button>
          </el-form-item>
        </el-form>
        <span v-if="dialogType === '新建'" slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="confirmAdd('nodeForm')"
          >确 定</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import {
  getAllUser,
  getProcessList,
  createProcess,
  deleteProcess,
  getProcessDetail
} from '@/api/system'
import moment from 'moment'
const defaultNode = {
  name: '',
  createBy: '',
  nodeList: [
    {
      name: '',
      userId: ''
    }
  ],
  taskList: []
}
export default {
  data() {
    return {
      node: Object.assign({}, defaultNode),
      loading: false,
      keyword: '',
      dialogVisible: false,
      dialogType: '新建',
      title: '',
      tableData: [],
      allUsers: [],
      multipleSelection: [],
      rules: {
        name: [{ required: true, message: '请输入流程名称', trigger: 'blur' }]
      },
      currentPage: 1,
      pageSize: 10,
      total: 0
    }
  },
  computed: {
    setLabel() {
      return function(index) {
        const value = index + 1
        return '节点' + value
      }
    }
  },
  mounted() {
    this.initAll()
  },
  methods: {
    handleSizeChange(val) {
      this.pageSize = val
      this.getProcessList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getProcessList()
    },
    search() {
      this.getProcessList()
    },
    initAll() {
      this.loading = true
      const datas = {
        keyword: this.keyword ? this.keyword : '',
        current: this.currentPage,
        size: this.pageSize
      }
      Promise.all([getProcessList(datas), getAllUser({})])
        .then(([one, two]) => {
          this.loading = false
          // 获取流程列表
          this.tableData = one.data.records
          this.total = one.data.total
          // 获取全部用户
          this.allUsers = two.data
        })
        .catch(err => {
          console.log(err)
        })
    },
    async getProcessList() {
      this.loading = true
      const datas = {
        keyword: this.keyword ? this.keyword : '',
        current: this.currentPage,
        size: this.pageSize
      }
      const { data } = await getProcessList(datas)
      this.loading = false
      this.tableData = data.records
      this.total = data.total
    },
    handleAdd() {
      if (this.$refs['nodeForm'] !== undefined) {
        this.$refs['nodeForm'].resetFields()
      }
      this.node = Object.assign({}, defaultNode)
      this.node.nodeList = [
        {
          name: '',
          userId: ''
        }
      ]
      this.dialogType = '新建'
      this.dialogVisible = true
    },
    confirmAdd(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          const datas = {
            name: this.node.name,
            createBy: Number(localStorage.getItem('userId')),
            taskList: this.node.nodeList
          }
          await createProcess(datas)
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: '新建成功'
          })
          // 获取流程列表
          this.getProcessList()
        } else {
          return false
        }
      })
    },
    // 查看详情
    async handleCheck(scope) {
      const { data } = await getProcessDetail({ id: scope.id })
      this.node.name = data.name
      this.node.nodeList = data.taskList
      this.dialogType = '查看'
      this.dialogVisible = true
    },
    // 确认删除
    batchDeletion(scope) {
      this.$confirm('是否删除该条流程？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        deleteProcess({ id: scope.id })
          .then(res => {
            this.$message({
              type: 'success',
              message: '删除成功!'
            })
            const totalPage = Math.ceil((this.total - 1) / this.pageSize) // 总页数
            this.currentPage =
              this.currentPage > totalPage ? totalPage : this.currentPage
            this.currentPage = this.currentPage < 1 ? 1 : this.currentPage
            // 刷新表格数据
            this.getProcessList()
          })
          .catch(err => {
            console.log(err)
          })
      })
    },
    addNode() {
      this.node.nodeList.push({
        name: '',
        userId: ''
      })
    },
    deleteNode(index) {
      this.node.nodeList.splice(index, 1)
    }
  }
}
</script>
