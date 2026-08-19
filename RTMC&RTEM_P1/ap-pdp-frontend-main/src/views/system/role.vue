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
          <el-button type="primary" @click="handleAddRole">添加</el-button>
        </div>
      </div>
      <el-row>
        <el-table v-loading="loading" :data="tableData">
          <el-table-column prop="name" label="名称" />
          <el-table-column prop="remark" label="备注" />
          <el-table-column fixed="right" label="权限" width="100">
            <template slot-scope="scope">
              <el-button
                type="text"
                @click="handleEdit(scope.row)"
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
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </el-row>
      <el-dialog
        :title="dialogType === '编辑' ? '编辑角色' : '添加角色'"
        :visible.sync="dialogVisible"
        width="600px"
      >
        <el-form
          ref="roleForm"
          :model="role"
          label-width="80px"
          label-position="right"
          :rules="rules"
        >
          <el-form-item label="角色名称" prop="name">
            <el-input v-model.trim="role.name" placeholder="角色名称" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input
              v-model="role.remark"
              :autosize="{ minRows: 2, maxRows: 4 }"
              type="textarea"
              placeholder="角色备注"
            />
          </el-form-item>
          <el-form-item label="权限菜单">
            <el-tree
              ref="tree"
              :check-strictly="checkStrictly"
              :data="routesData"
              :props="defaultProps"
              show-checkbox
              node-key="menuId"
              class="permission-tree"
            />
          </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="confirmRole('roleForm')"
          >确 定</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import {
  getRoleList,
  getAllMenus,
  addRole,
  updateRole,
  getMenusById,
  deleteRole
} from '@/api/system'
import { treeData } from '@/utils'
const defaultRole = {
  roleId: '',
  name: '',
  remark: '',
  menuInfos: []
}
export default {
  data() {
    return {
      role: Object.assign({}, defaultRole),
      loading: false,
      dialogType: '添加',
      keyword: '',
      allMenus: [],
      rolesList: [],
      tableData: [],
      dialogVisible: false,
      checkStrictly: true,
      currentPage: 1,
      pageSize: 10,
      total: 0,
      defaultProps: {
        children: 'children',
        label: 'name'
      },
      rules: {
        name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }]
      }
    }
  },
  computed: {
    routesData() {
      return this.allMenus
    }
  },
  mounted() {
    this.initData()
  },
  methods: {
    handleSizeChange(val) {
      this.pageSize = val
      this.getRoleList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getRoleList()
    },
    table_index(index) {
      return (this.currentPage - 1) * this.pageSize + index + 1
    },
    initData() {
      this.loading = true
      const datas = {
        keyword: this.keyword ? this.keyword : '',
        current: this.currentPage,
        size: this.pageSize
      }
      Promise.all([getRoleList(datas), getAllMenus({})])
        .then(([one, two]) => {
          // 获取角色列表
          this.tableData = one.data.records
          this.total = one.data.total
          this.loading = false
          // 获取全部菜单
          this.allMenus = treeData(two.data, 'menuId', 'parentId', 'children')
        })
        .catch(err => {
          console.log(err)
        })
    },
    search() {
      this.getRoleList()
    },
    getRoleList() {
      const datas = {
        keyword: this.keyword ? this.keyword : '',
        current: this.currentPage,
        size: this.pageSize
      }
      getRoleList(datas)
        .then(res => {
          this.tableData = res.data.records
          this.total = res.data.total
          this.loading = false
        })
        .catch(err => {
          console.log(err)
        })
    },
    handleAddRole() {
      this.role = Object.assign({}, defaultRole)
      if (this.$refs.tree) {
        this.$refs.tree.setCheckedNodes([])
      }
      this.dialogType = '添加'
      this.dialogVisible = true
    },
    async handleEdit(scope) {
      const { data } = await getMenusById({ id: scope.roleId }) // 获取角色下的菜单
      this.dialogType = '编辑'
      this.role.roleId = scope.roleId
      this.role.name = scope.name
      this.role.remark = scope.remark
      this.dialogVisible = true
      this.checkStrictly = true
      this.$nextTick(() => {
        this.$refs.tree.setCheckedNodes(data)
        this.checkStrictly = true
      })
    },
    handleDelete(scope) {
      this.$confirm('是否删除该角色？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
        .then(async() => {
          await deleteRole({ id: scope.roleId })
          this.$message({
            type: 'success',
            message: '删除成功!'
          })
          const totalPage = Math.ceil((this.total - 1) / this.pageSize) // 总页数
          this.currentPage =
            this.currentPage > totalPage ? totalPage : this.currentPage
          this.currentPage = this.currentPage < 1 ? 1 : this.currentPage
          // 刷新角色列表
          this.getRoleList()
        })
        .catch(err => {
          console.error(err)
        })
    },
    confirmRole(formName) {
      this.$refs[formName].validate(async valid => {
        if (valid) {
          const isEdit = this.dialogType === '编辑'
          const checkedKeys = this.$refs.tree.getCheckedKeys() // 获取全选菜单
          const HalfCheckedKeys = this.$refs.tree.getHalfCheckedKeys() // 获取半选菜单
          const allKedys = [...checkedKeys, ...HalfCheckedKeys] // 所有菜单
          this.role.menuInfos = this.formatList(allKedys)
          const datas = {
            roleId: this.role.roleId,
            name: this.role.name,
            remark: this.role.remark,
            menuInfos: this.role.menuInfos
          }
          if (isEdit) {
            await updateRole(datas) // 编辑角色
          } else {
            delete datas.roleId
            await addRole(datas) // 添加角色
          }
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          // 重新获取角色列表
          this.getRoleList()
        } else {
          return false
        }
      })
    },
    formatList(tree) {
      let list = [] // 结果lsit
      for (const i in tree) {
        list.push({ menuId: tree[i] })
      }
      return list
    },
    treeToList(tree) {
      let list = [] // 结果lsit
      for (const i in tree) {
        let node = tree[i]
        if (node.children !== undefined) {
          // 遍历树的第一层,只有一个根结点
          list.push(node.menuId) // 加入根节点
          this.toListDF(node.children, list, node.menuId) // 遍历子树,并加入到list中.
        }
      }
      return list
    },
    toListDF(tree, list, parentId) {
      for (const i in tree) {
        // 遍历最上层
        // 将当前树放入list中
        let node = tree[i]
        list.push(node.menuId)
        // 如果有子结点,再遍历子结点
        if (node.children !== undefined) {
          this.toListDF(node.children, list, node.menuId) // 递归
        }
      }
    }
  }
}
</script>
<style lang="scss" scoped>
.permission-tree {
  height: auto;
}
</style>
