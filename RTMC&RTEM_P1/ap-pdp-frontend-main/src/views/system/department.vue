<template>
  <div class="xiot-container">
    <el-card>
      <el-row :gutter="20" class="elRow">
        <el-col :span="6">
          <div v-loading="loadingTree" class="page-wrapper">
            <div class="filterText">
              <el-input v-model="filterText" placeholder="输入关键字搜索" suffix-icon="el-icon-search" />
            </div>
            <el-row type="flex" justify="space-between" style="margin-top:10px">
              <el-button type="primary" @click="openDialog('添加')">添加子部门</el-button>
              <el-button type="primary" plain @click="deleteDepartment">删除</el-button>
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
        <el-col :span="18">
          <div v-if="departmentId !== ''" v-loading="loading" class="app-right">
            <div class="app-right-content">
              <div class="detail-list">
                <div class="title">
                  部门管理&nbsp;&nbsp;&nbsp;&nbsp;
                  <el-button
                    type="text"
                    icon="el-icon-edit"
                    size="large"
                    @click="openDialog('编辑')"
                  >编辑</el-button>
                </div>
                <el-row class="xiot-descriptions">
                  <el-col :span="8">
                    <el-col :span="8" class="label">名称</el-col>
                    <el-col :span="16">{{ ruleForm.name }}</el-col>
                  </el-col>
                  <el-col :span="8">
                    <el-col :span="8" class="label">职能</el-col>
                    <el-col :span="16">{{ ruleForm.func }}</el-col>
                  </el-col>
                  <el-col :span="8">
                    <el-col :span="8" class="label">地址</el-col>
                    <el-col :span="16">{{ ruleForm.address }}</el-col>
                  </el-col>
                </el-row>
                <el-row class="xiot-descriptions">
                  <el-col :span="8">
                    <el-col :span="8" class="label">等级</el-col>
                    <el-col :span="16">{{ ruleForm.level }}</el-col>
                  </el-col>
                  <el-col :span="8">
                    <el-col :span="8" class="label">是否职位</el-col>
                    <el-col :span="16">{{ formatDisplay(ruleForm.isPosition) }}</el-col>
                  </el-col>
                  <el-col :span="8">
                    <el-col :span="8" class="label">是否启用</el-col>
                    <el-col :span="16">{{ formatDisplay(ruleForm.status) }}</el-col>
                  </el-col>
                </el-row>
              </div>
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
    </el-card>
    <el-dialog :title="title" :visible.sync="dialogVisible" width="600px">
      <el-form
        ref="addForm"
        label-width="100px"
        :model="addForm"
        :rules="rules"
      >
        <el-form-item label="部门名称" prop="name">
          <el-input v-model.trim="addForm.name" style="width: 95%;" />
        </el-form-item>
        <el-form-item label="职能">
          <el-input v-model.trim="addForm.func" style="width: 95%;" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="addForm.address" style="width: 95%;" />
        </el-form-item>
        <el-form-item label="等级" prop="level">
          <el-input v-model.trim="addForm.level" style="width: 95%;" />
        </el-form-item>
        <el-form-item label="是否职位" prop="isPosition">
          <el-switch v-model="addForm.isPosition" />
        </el-form-item>
        <el-form-item label="是否启用" prop="status">
          <el-switch v-model="addForm.status" />
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button
          v-repeatClick
          type="primary"
          @click="submitForm('addForm')"
        >确 定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import {
  GetDepartmentTree,
  GetDepartmentDetail,
  addDepartment,
  editDepartment,
  deleteDepartment
} from '@/api/system'
import { treeData } from '@/utils'
export default {
  data() {
    const validateLevel = (rule, value, callback) => {
      if (value !== '') {
        const isLevel = new RegExp('^[1-9]([0-9])*$').test(value)
        if (!isLevel) {
          callback(new Error('等级必须为正整数'))
        }
        callback()
      }
      callback()
    }
    return {
      loading: false,
      loadingTree: false,
      departmentTree: [],
      departmentId: '',
      parentId: '',
      filterText: '',
      dialogImageUrl: '',
      dialogVisible: false,
      title: '',
      ruleForm: {
        name: '',
        func: '',
        address: '',
        level: '',
        isPosition: '',
        status: ''
      },
      addForm: {
        parentId: '', // 父部门ID
        name: '',
        func: '',
        address: '',
        level: '',
        isPosition: false,
        status: false
      },
      rules: {
        name: [{ required: true, message: '请输入部门名称', trigger: 'blur' }],
        level: [{ validator: validateLevel, trigger: 'blur' }]
      }
    }
  },
  watch: {
    filterText(val) {
      this.$refs.tree.filter(val)
    }
  },
  mounted() {
    this.GetDepartmentTree()
  },
  methods: {
    GetDepartmentTree() {
      this.loadingTree = true
      GetDepartmentTree({})
        .then(res => {
          this.departmentTree = treeData(
            res.data,
            'departmentId',
            'parentId',
            'children'
          )
          this.loadingTree = false
        })
        .catch(error => {
          console.log(error)
          this.loadingTree = false
        })
    },
    filterNode(value, data) {
      if (!value) return true
      return data.name.indexOf(value) !== -1
    },
    openDialog(opName) {
      if (this.departmentId === '') {
        return this.$message.warning('请先选中左侧部门')
      }
      if (opName === '添加') {
        this.title = '添加部门'
        if (this.$refs['addForm'] !== undefined) {
          this.resetForm('addForm')
        }
        this.addForm.name = ''
        this.addForm.func = ''
        this.addForm.address = ''
        this.addForm.level = ''
        this.addForm.isPosition = false
        this.addForm.status = false
      } else {
        this.title = '编辑部门'
        this.addForm.name = this.ruleForm.name
        this.addForm.func = this.ruleForm.func
        this.addForm.address = this.ruleForm.address
        this.addForm.level = this.ruleForm.level
        this.addForm.isPosition = this.formatData(this.ruleForm.isPosition)
        this.addForm.status = this.formatData(this.ruleForm.status)
      }
      this.dialogVisible = true
    },
    deleteDepartment() {
      if (this.departmentId === '') {
        return this.$message.warning('请先选中某个部门！')
      }
      const datas = {
        ids: this.departmentId
      }
      deleteDepartment(datas)
        .then(res => {
          this.$message({
            type: 'success',
            message: '删除成功!'
          })
          // 重新获取部门树
          this.GetDepartmentTree()
          this.departmentId = ''
          this.parentId = ''
          this.resetRuleForm()
        })
        .catch(err => {
          console.log(err)
        })
    },
    getCurrentNode(node, data) {
      this.departmentId = node.departmentId
      this.parentId = node.parentId
      // 获取部门详情
      this.GetDepartmentDetail(node.departmentId)
    },
    GetDepartmentDetail(departmentId) {
      this.loading = true
      const datas = {
        id: departmentId
      }
      GetDepartmentDetail(datas)
        .then(res => {
          // 用于展示
          this.ruleForm.name = res.data.name
          this.ruleForm.func = res.data.func
          this.ruleForm.address = res.data.address
          this.ruleForm.level = res.data.level
          this.ruleForm.isPosition = res.data.isPosition
          this.ruleForm.status = res.data.status
          this.loading = false
        })
        .catch(() => {
          this.loading = false
        })
    },
    submitForm(formName) {
      this.$refs[formName].validate(valid => {
        if (valid) {
          if (this.title === '添加部门') {
            this.addDepartment()
          } else {
            this.editDepartment()
          }
        } else {
          return false
        }
      })
    },
    resetRuleForm() {
      this.ruleForm.name = ''
      this.ruleForm.func = ''
      this.ruleForm.address = ''
      this.ruleForm.level = ''
      this.ruleForm.isPosition = ''
      this.ruleForm.status = ''
    },
    addDepartment() {
      const datas = {
        parentId: this.departmentId,
        name: this.addForm.name,
        func: this.addForm.func,
        address: this.addForm.address,
        level: this.addForm.level,
        isPosition: this.formatData(this.addForm.isPosition),
        status: this.formatData(this.addForm.status)
      }
      addDepartment(datas)
        .then(res => {
          this.$message({
            type: 'success',
            message: '添加成功!'
          })
          this.dialogVisible = false
          // 重新获取部门树
          this.GetDepartmentTree()
          this.departmentId = ''
          this.parentId = ''
          this.resetRuleForm()
        })
        .catch(err => {
          console.log(err)
        })
    },
    editDepartment() {
      const datas = {
        departmentId: this.departmentId,
        parentId: this.parentId,
        name: this.addForm.name,
        func: this.addForm.func,
        address: this.addForm.address,
        level: this.addForm.level,
        isPosition: this.formatData(this.addForm.isPosition),
        status: this.formatData(this.addForm.status)
      }
      editDepartment(datas)
        .then(res => {
          this.$message({
            type: 'success',
            message: '更新成功!'
          })
          this.dialogVisible = false
          // 重新获取部门信息
          this.GetDepartmentDetail(this.departmentId)
        })
        .catch(err => {
          console.log(err)
        })
    },
    resetForm(formName) {
      this.$refs[formName].resetFields()
    },
    formatData(data) {
      let result
      switch (data) {
        case 0:
          result = false
          break
        case 1:
          result = true
          break
        case false:
          result = 0
          break
        case true:
          result = 1
          break
      }
      return result
    },
    formatDisplay(data) {
      let result
      switch (data) {
        case 0:
          result = '否'
          break
        case 1:
          result = '是'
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
