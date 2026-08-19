<template>
  <div class="xiot-container">
    <el-card>
      <div class="filter-container">
        <el-select v-model="value" clearable placeholder="选择类别">
          <el-option
            v-for="item in dictType"
            :key="item.type"
            :label="item.description"
            :value="item.type"
          />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <div class="right-button">
          <el-button type="primary" @click="handleCalc">测试接口(勿用)</el-button>
          <el-button type="primary" @click="handleAddDict">添加</el-button>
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
            <el-table-column
              type="selection"
              :selectable="selectable"
              width="55"
            />
            <el-table-column prop="id" label="编号" />
            <el-table-column prop="name" label="标签名" />
            <el-table-column prop="value" label="数据值" />
            <el-table-column prop="type" label="类型" />
            <el-table-column prop="description" label="描述" />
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
          ref="dictForm"
          label-width="100px"
          :model="dict"
          :rules="rules"
        >
          <el-form-item label="标签名" prop="name">
            <el-input v-model.trim="dict.name" style="width: 95%;" />
          </el-form-item>
          <el-form-item label="数据值" prop="value">
            <el-input v-model.trim="dict.value" style="width: 95%;" />
          </el-form-item>
          <el-form-item label="类型" prop="type">
            <el-input v-model.trim="dict.type" style="width: 95%;" />
          </el-form-item>
          <el-form-item label="排序(升序)">
            <el-input v-model.trim="dict.sort" style="width: 95%;" />
          </el-form-item>
          <el-form-item label="描述">
            <el-input
              v-model="dict.description"
              type="textarea"
              style="width: 95%;"
            />
          </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="confirmDict('dictForm')"
          >确 定</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import {
  getDictList,
  getDictTypeList,
  addDict,
  updateDict,
  deleteDict
} from '@/api/system'
import { calculation } from '@/api/equipment'
import moment from 'moment'
const defaultDict = {
  parentId: 0,
  id: '',
  name: '',
  value: '',
  type: '',
  description: '',
  sort: ''
}
export default {
  data() {
    return {
      dict: Object.assign({}, defaultDict),
      value: '',
      loading: false,
      dialogVisible: false,
      dialogType: '添加',
      tableData: [],
      multipleSelection: [],
      rules: {
        name: [{ required: true, message: '请输入标签名', trigger: 'blur' }],
        value: [{ required: true, message: '请输入数据值', trigger: 'blur' }],
        type: [{ required: true, message: '请输入类型', trigger: 'blur' }]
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

    handleCalc(){
      const timestamp = new Date().getTime() - (7 * 24 * 60 * 60 * 1000)
      calculation({
        startTime: moment(new Date(timestamp)).format('YYYY-MM-DD'),
        endTime: moment(new Date()).format('YYYY-MM-DD'),
      })
    },

    // 不存在tenantId的为默认不可选中操作
    selectable(row, index) {
      if (row.tenantId) {
        return true
      } else {
        return false
      }
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.getDictList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getDictList()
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
        size: this.pageSize,
        type: this.value
      }
      this.loading = true
      Promise.all([getDictList(datas), getDictTypeList({})])
        .then(([one, two]) => {
          this.loading = false
          // 获取字典列表
          this.tableData = one.data.records
          this.total = one.data.total
          // 获取全部字典类型
          this.dictType = two.data
        })
        .catch(err => {
          console.log(err)
        })
    },
    search() {
      this.getDictList()
    },
    getDictList() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize,
        type: this.value
      }
      this.loading = true
      getDictList(datas)
        .then(res => {
          this.loading = false
          this.tableData = res.data.records
          this.total = res.data.total
        })
        .catch(err => {
          console.log(err)
        })
    },
    handleAddDict() {
      if (this.$refs['dictForm'] !== undefined) {
        this.$refs['dictForm'].resetFields()
      }
      this.dict = Object.assign({}, defaultDict)
      this.dialogType = '添加'
      this.dialogVisible = true
    },
    handleEdit(scope) {
      if (this.$refs['dictForm'] !== undefined) {
        this.$refs['dictForm'].resetFields()
      }
      this.dict = Object.assign({}, defaultDict)
      this.dialogType = '编辑'

      this.dict.id = scope.id
      this.dict.parentId = scope.parentId
      this.dict.name = scope.name
      this.dict.value = scope.value
      this.dict.type = scope.type
      this.dict.description = scope.description
      this.dict.sort = scope.sort

      this.dialogVisible = true
    },
    confirmDict(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          const isEdit = this.dialogType === '编辑'
          const datas = {
            id: this.dict.id,
            parentId: this.dict.parentId ? this.dict.parentId : 0,
            name: this.dict.name,
            value: this.dict.value,
            type: this.dict.type,
            description: this.dict.description,
            sort: this.dict.sort,
            remarks: this.dict.remarks
          }
          if (isEdit) {
            await updateDict(datas) // 编辑字典
          } else {
            delete datas.id
            await addDict(datas) // 添加字典
          }
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          // 刷新字典表格数据
          this.getDictList()
        } else {
          return false
        }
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
        confirm = '是否批量删除数据？'
        delTotal = ids.length
      } else {
        confirm = '是否删除该条数据？'
        delTotal = 1
      }
      const datas = ids.toString()
      this.$confirm(confirm, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        deleteDict({ ids: datas })
          .then(res => {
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
            // 刷新字典表格数据
            this.getDictList()
          })
          .catch(err => {
            console.log(err)
          })
      })
    }
  }
}
</script>
