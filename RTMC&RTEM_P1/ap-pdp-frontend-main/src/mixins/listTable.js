import { Message } from 'element-ui'

/**
  - @description table 页面表格操作方法封装
  - @param {Function} api 获取表格数据 api 方法(必传)
  - @param {Object} initParam 获取数据初始化参数(非必传，默认为{})
  - @param {Boolean} isPageable 是否有分页(非必传，默认为true)
  - @param {Boolean} manual 是否手动触发(非必传，默认为false)
  - @param {Function} dataCallBack 对后台返回的数据进行处理的方法(非必传)
  - */

/*
 * @Description:列表table的一些公用方法
 */
// import { execlExport } from '@/utils/exports'
// import { formatDate } from '@/utils'
import { getToken } from '@/utils/auth'
// import { mapGetters } from 'vuex'
export default {
  computed: {
    // ...mapGetters(['userId', 'name', 'avatar', 'roles', 'permissions']),
    // isCommon() { // 是否是普通用户
    //   return this.roles.includes('common')
    // }
  },
  data() {
    return {
      orderImport: { // 导入弹窗表单
        baseUrl: process.env.VUE_APP_BASE_API,
        uploadHeader: {
          'Authorization': 'Bearer ' + getToken()
        },
        fileList: [],
        orderImportDialog: false, // 导入弹窗开关
        title: '导入', // 每个表单不一样，到时候得修改
        label: '导入' // 每个表单不一样，到时候得修改
      },
      state: {
        // 表格数据
        tableData: [],
        tableHeaders: [],
        isPageable: true, // 表格是否有分页
        // 分页数据
        pagination: {
          // 当前页数
          current: 1,
          // 每页显示条数
          pageSize: 20,
          // 总条数
          total: 0,
          pageSizes: [10, 20, 50]

        },
        // 查询参数(只包括查询)
        searchParam: {},
        // 初始化默认的查询参数
        searchInitParam: {},
        // 总参数(包含分页和查询参数)
        totalParam: {},
        // 是否加载中
        loading: false,
        // 接口返回的所有内容
        responseData: null,
        dialogVisible: false, // 弹窗开关
        formType: 'add', // 表单类型
        formData: {}, // 表单编辑回显数据
        addFormRef: null// 新增表单实例
      }
    }
  },

  updated(){
    this.state.searchInitParam = { ...this.state.searchInitParam } // 初始化查询参数
  },

  methods: {
    // 修改导入弹窗的text文本
    updateImportText(title) {
      this.orderImport.title = title
    },
    // 导入
    handleImport() {
      this.orderImport.orderImportDialog = true
    },
    // 导出 ids导出数组ids url导出接口 text导出提示文本 meathod导出方式（get、post）
    handleDownload(ids, url, text, method = 'post') {
      const tip = ids.length ? `是否导出选中的${text}数据?` : `是否导出${text}所有数据`
      this.$confirm(tip, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(function () {
        if (ids.length) { // 有选中项
          execlExport(ids, { options: '' }, `/${url}`, text + formatDate(new Date()).toString(), method)
        } else { // 全量导出
          execlExport(ids, { options: 'all' }, `/${url}`, text + formatDate(new Date()).toString(), method)
        }
      })
    },
    // 上传成功
    handleImportantSuccess(res) {
      if (res.code == '0000') {
        this.$message.success('导入成功')
        this.search()
      } else {
        this.$message.error(res.msg)
      }
      this.orderImport.fileList = []
      this.orderImport.orderImportDialog = false
    },
    // 获取列表数据
    async getTableData() {
      this.state.tableData = []
      // this.state.pagination.total = 0
      try {
        // 合并查询参数
        Object.assign(this.state.searchParam, this.state.isPageable ? this.state.pagination : {})
        this.state.loading = true
        const data = await this.api.getApi(this.state.searchParam)

        this.state.tableData = []
        if (!data.data.records.length) {
          this.updatePagination({ total: 0}) 
          return
        }
        this.state.responseData = data.data
        const {
          total
        } = data.data // 接口返回内容的数据格式
        this.state.tableData = data.data.records
        // 对分页参数进行更新
        this.state.isPageable && this.updatePagination({
          total
        })

        // 临时增加事件总线通知刷新下拉菜单数据
        this.$eventBus.$emit('refreshOptions')
      } catch (err) {
        console.log('getTableData err:', err)
      } finally {
        this.state.loading = false
      }
    },
    updatePagination(resPageable) {
      Object.assign(this.state.pagination, resPageable)
    },

    search(query = {}) {
      if(this.state.searchParam.search || this.state.searchParam.level || this.state.searchParam.status || this.state.searchParam.area){
        // 特殊处理历史报警传status = 4
        if(this.state.searchParam.status!==4){
          this.state.pagination.current = 1
        }
      }
      // 查询存在参数则带参数进行分页查询
      if (Object.keys(query).length !== 0) {
        this.state.searchParam = query
      }
      this.getTableData()
    },
    reset() {
       // 重置分页
      this.state.pagination.current = 1

      // 清空筛选条件（如果有这些属性）
      if (this.state.currentLevel !== undefined) this.state.currentLevel = ''
      if (this.state.currentStatus !== undefined) this.state.currentStatus = ''

      // 恢复查询参数为初始值
      this.state.searchParam = { ...this.state.searchInitParam }

      // 可选：重置表格选中项
      if (this.$refs.table && this.$refs.table.clearSelection) {
        this.$refs.table.clearSelection()
      }

      // 重新查询
      this.search()
    },

    handleSizeChange(val) {
      this.state.pagination.current = 1
      this.state.pagination.pageSize = val
      this.search()
    },

    handleCurrentChange(val) {
      this.state.pagination.current = val
      this.getTableData()
    },
    
    // 表格按钮
    handleClickBtn(type, row) {
      const self = this
      switch (type) {
        case 'add':
          this.state.formType = 'add'
          // this.state.formData = row
          this.state.dialogVisible = true
          this.getInstance()
          this.resetForm()
          break
        case 'edit':
          this.state.formType = 'edit'
          this.state.formData = row
          this.state.oldData = row
          this.state.dialogVisible = true
          this.getInstance()
          break
        case 'pdfView':
          this.$eventBus.$emit('pdfView', row)
          break
        case 'downLoad':
          this.$eventBus.$emit('pdfDownLoad', row)
          break
        case 'view':
          this.state.formType = 'view'
          this.state.formData = row
          this.state.dialogVisible = true
          break
        case 'delete':
          this.state.oldData = row
          this.$confirm('确定删除吗?', '提示', {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
          }).then(() => {
            self.api.delApi(this.state.oldData, row.id || row.tenantId || row.failureModeId || row.alarmConId).then((res) => {
              self.state.dialogVisible = false
              Message.success('删除成功')
              self.search()
            })
          }).catch(err => {
            console.log(err)
          })

          break
      }
    },
    // 新增编辑表单实例
    getInstance() {
      setTimeout(() => {
        if (this.tabName && Array.isArray(this.$refs.addFormRef)) {
          this.addFormRef = this.$refs.addFormRef[this.curTabIndex] // 新增表单实例
        } else {
          this.addFormRef = this.$refs.addFormRef // 新增表单实例
        }
      })
    },
    // 重置表单
    resetForm() {
      if (this.addFormRef) {
        this.addFormRef.resetForm()
      }
    },

    // 弹窗确认
    async dialogSubmit() {
      if (!this.addFormRef) { return }
      const formCallback = await this.addFormRef.submitForm()
      const oldData = formCallback.oldData || this.state.oldData
      if (formCallback) {
        if (formCallback.formType === 'add') {
          this.api.addApi(formCallback.ruleForm).then((res) => {
            Message.success('新增成功')
            this.search()
            this.resetForm()
            setTimeout(() => {
              this.state.dialogVisible = false
            })

          })
        } else {
          const params = {
            ...formCallback.ruleForm
          }
          if (formCallback.tenantId) {
            params.tenantId = formCallback.tenantId
          } else if (formCallback.failureModeId) {
            params.failureModeId = formCallback.failureModeId
          }
          else {
            params.id = formCallback.id
          }
          this.api.updateApi(oldData, params).then((res) => {
            Message.success('编辑成功')
            this.search()
            this.resetForm()
            setTimeout(() => {
              this.state.dialogVisible = false
            })
          })
        }
      }

    },
    // 导出 ids导出数组ids url导出接口 text导出提示文本 meathod导出方式（get、post）
    // handleDownload(ids, url, text, method = 'post') {
    //   let tip = ids.length ? `是否导出选中的${text}数据?` : `是否导出${text}所有数据`
    //   this.$confirm(tip, "提示", {
    //     confirmButtonText: "确定",
    //     cancelButtonText: "取消",
    //     type: "warning"
    //   }).then(function () {
    //     if (ids.length) { // 有选中项
    //       execlExport(ids, { options: '' }, `/${url}`, text + formatDate(new Date()).toString(), method)
    //     } else { // 全量导出
    //       execlExport(ids, { options: 'all' }, `/${url}`, text + formatDate(new Date()).toString(), method)
    //     }
    //   })
    // },
  }
}
