<template>
	<!-- 数据配置 -->
	<div class="index">
		<div class="el-tabs">
			<el-tabs type="border-card" v-model="tabName" @tab-click="handleTab">
				<el-tab-pane v-for="(item,index) in tabs" :key="index" :label="item.label" :name="item.tabName">
				</el-tab-pane>
			</el-tabs>
			<!-- 内容区域 -->
			<div class="tabs__content">
				<slot></slot>
				<!-- 查询 -->
				<div class="form-flex form-wrap gap-4 items-center">
					<el-select style="margin-right: 10px;" v-if="['guidanceDocument'].includes(tabName)" v-model="state.searchParam.type" placeholder="请选择指导文件类型">
						<el-option v-for="(item,index) in guidebookTypeOptions" :key="item.id" :label="item.name" :value="item.id" />
					</el-select>
					<el-input v-model="state.searchParam.search" @keyup.enter="search()" style="width: 265px;margin-right:10px" placeholder="请输入关键字" suffix-icon="el-icon-search" />
					<el-button class="query-btn" type="primary" icon="el-icon-search" @click="search()">查询</el-button>
					<el-button type="primary" @click="reset()">重置</el-button>
				</div>
				<!-- 表格按钮 -->
				<div class="form-flex form-wrap gap-4 items-center table-button">
					<el-button class="add-btn" type="primary" @click="handleClickBtn('add')">新建</el-button>
					<!-- <el-button type="primary" @click="getImportTemplate">获取导入模板</el-button> -->
					<el-button v-if="['device','sensor','dataPoint'].includes(tabName)" type="primary" @click="handleImport">导入</el-button>
					<!-- <el-button type="primary" @click="exportData">导出</el-button> -->
					<el-dropdown v-if="['device','sensor','dataPoint'].includes(tabName)" placement="bottom" style="margin-left: 10px;">
						<el-button> 导出 </el-button>
						<template #dropdown>
							<el-dropdown-menu>
								<el-dropdown-item @click.native="getImportTemplate">导出模板</el-dropdown-item>
								<el-dropdown-item @click.native="exportData">导出数据</el-dropdown-item>
							</el-dropdown-menu>
						</template>
					</el-dropdown>
				</div>
				<!-- 新增编辑表单弹窗 -->
				<listDialog v-if="state.dialogVisible" ref="listDialog" :dialogVisible.sync="state.dialogVisible" :dialogTitle="state.formType === 'add' ? '新建'+ dialogTitle :'编辑'+ dialogTitle" :dialogType="state.formType" dialogWidth="600px" @resetForm="resetForm('dialog')" @dialogSubmit="dialogSubmit()">
					<template slot="default">
						<!-- <AddDevice v-if="tabName === 'device'" :dialogVisible="state.dialogVisible" :formType="state.formType" :formData="state.formData" :sensorIdOptions="sensorIdOptions" :sensorTypeOptions="sensorTypeOptions" :dataTypeOptins="dataTypeOptins" :dataPointTypeOptins="dataPointTypeOptins" :deviceAllList="deviceAllList" :modeAllList="modeAllList" ref="addFormRef"></AddDevice>
						<AddSensor v-if="tabName === 'sensor'" :dialogVisible="state.dialogVisible" :formType="state.formType" :formData="state.formData" :sensorIdOptions="sensorIdOptions" :sensorTypeOptions="sensorTypeOptions" :dataTypeOptins="dataTypeOptins" :dataPointTypeOptins="dataPointTypeOptins" :deviceAllList="deviceAllList" :modeAllList="modeAllList" ref="addFormRef"></AddSensor>
						<AddDataPoint v-if="tabName === 'dataPoint'" :dialogVisible="state.dialogVisible" :formType="state.formType" :formData="state.formData" :sensorIdOptions="sensorIdOptions" :sensorTypeOptions="sensorTypeOptions" :dataTypeOptins="dataTypeOptins" :dataPointTypeOptins="dataPointTypeOptins" :deviceAllList="deviceAllList" :modeAllList="modeAllList" ref="addFormRef"></AddDataPoint>
						<AddFailureMode v-if="tabName === 'failureMode'" :dialogVisible="state.dialogVisible" :formType="state.formType" :formData="state.formData" :sensorIdOptions="sensorIdOptions" :sensorTypeOptions="sensorTypeOptions" :dataTypeOptins="dataTypeOptins" :dataPointTypeOptins="dataPointTypeOptins" :deviceAllList="deviceAllList" :modeAllList="modeAllList" ref="addFormRef"></AddFailureMode>
						<AddGuidanceDocument v-if="tabName === 'guidanceDocument'" :dialogVisible="state.dialogVisible" :formType="state.formType" :formData="state.formData" :sensorIdOptions="sensorIdOptions" :sensorTypeOptions="sensorTypeOptions" :dataTypeOptins="dataTypeOptins" :dataPointTypeOptins="dataPointTypeOptins" :deviceAllList="deviceAllList" :modeAllList="modeAllList" ref="addFormRef"></AddGuidanceDocument> -->
						<component v-if="state.dialogVisible"  :is="tabs[curTabIndex].pageName" :dialogVisible="state.dialogVisible" :formType="state.formType" :formData="state.formData" :sensorIdOptions="sensorIdOptions" :sensorTypeOptions="sensorTypeOptions" :dataTypeOptins="dataTypeOptins" :dataPointTypeOptins="dataPointTypeOptins" :deviceAllList="deviceAllList" ref="addFormRef">
						</component>
						<!-- <AddDevice ref="addFormRef"></AddDevice> -->
					</template>
				</listDialog>
				<!-- 表格 -->
				<div class="main-box">
						<ListTable :formName="tabName" @handleClickBtn="handleClickBtn" @pdfView="pdfView" :tableData="state.tableData" :tableHeaders="state.tableHeaders" :handles="state.handles" :loading="state.loading">
						<!-- <template v-slot:dgInventoryInfoId="{value}">
							测试
						</template> -->
					</ListTable>
				</div>
				<!-- 分页 -->
				<div class="pagination" v-if="state.isPageable">
					<el-pagination background layout="->,total, sizes, prev, pager, next, jumper" :page-size="state.pagination.pageSize" :page-sizes="state.pagination.pageSizes" :current-page="state.pagination.current" :total="state.pagination.total" @size-change="handleSizeChange" @current-change="handleCurrentChange">
					</el-pagination>
				</div>

			</div>
		</div>

		<!-- 导入工单 -->
		<ImportDialog :url="importUrl" :orderImport="orderImport" @handleImportantSuccess="handleImportantSuccess"></ImportDialog>

		<el-dialog
			:title="name"
			:visible.sync="previewDialogVisible"
			width="60%"
			append-to-body
		>
			<div v-if="previewLoading" style="text-align:center;padding:40px 0;">
				<el-spinner type="circle" />
				<div>加载中...</div>
			</div>
			<div 
				class="preview-pdf" 
			v-else>
				<div v-if="previewPdfPages.length" class="preview-pdf-pages">
					<img v-for="(img, idx) in previewPdfPages" :key="idx" :src="img" style="width:100%;margin-bottom:10px;" />
				</div>
				<div v-else style="text-align:center;color:#999;">暂无内容</div>
			</div>
		</el-dialog>
	</div>
</template>

<script>
import { getToken } from '@/utils/auth'
import axios from 'axios'
import { exportExecl, baseExport } from '@/utils/export.js'

import ListTable from '@/components/CommonTable/index'
import listTableMixin from '@/mixins/listTable.js'
import ListDialog from '@/components/listDialog/index'
import ImportDialog from '@/components/importDialog/index'

import AddDevice from '@/views/config/dataConfig/addDevice'
import AddSensor from '@/views/config/dataConfig/addSensor'
import AddDataPoint from '@/views/config/dataConfig/addDataPoint'
import AddFailureMode from '@/views/config/dataConfig/addFailureMode'
import AddGuidanceDocument from '@/views/config/dataConfig/addGuidanceDocument'
import * as pdfjsLib from 'pdfjs-dist/es5/build/pdf'
import pdfWorker from 'pdfjs-dist/es5/build/pdf.worker.entry'

pdfjsLib.GlobalWorkerOptions.isEvalSupported = false // 关闭 eval 支持（防止漏洞）
// 配置 PDF.js worker 路径（关键！）
pdfjsLib.GlobalWorkerOptions.workerSrc = `//cdnjs.cloudflare.com/ajax/libs/pdf.js/${pdfjsLib.version}/pdf.worker.min.js`
// import {
// 	getProd as getApi,
// 	addProd as addApi,
// 	deleteProd as delApi,
// 	updateProd as updateApi,
// } from '@/api/config/dataConfig'
import { getDictList } from '@/api/system'

import {
	getDeviceList,
	addDevice,
	updateDevice,
	deleteDevice,
	getSensorList,
	addSensor,
	updateSensor,
	deleteSensor,
	getdataPointList,
	adddataPoint,
	updatedataPoint,
	deletedataPoint,
	getfailureModeList,
	addfailureMode,
	updatefailureMode,
	deletefailureMode,
	getguidanceList,
	addguidance,
	updateguidance,
	deleteguidance,
} from '@/api/config/dataConfig'

let apiMap = {
	get: {
		device: getDeviceList,
		sensor: getSensorList,
		dataPoint: getdataPointList,
		failureMode: getfailureModeList,
		guidanceDocument: getguidanceList,
	},
	add: {
		device: addDevice,
		sensor: addSensor,
		dataPoint: adddataPoint,
		failureMode: addfailureMode,
		guidanceDocument: addguidance,
	},
	update: {
		device: updateDevice,
		sensor: updateSensor,
		dataPoint: updatedataPoint,
		failureMode: updatefailureMode,
		guidanceDocument: updateguidance,
	},
	delete: {
		device: deleteDevice,
		sensor: deleteSensor,
		dataPoint: deletedataPoint,
		failureMode: deletefailureMode,
		guidanceDocument: deleteguidance,
	},
}

let importApi = {
	device: '/equipmentConfiguration/upload',
	sensor: '/sensorConfiguration/upload',
	dataPoint: '/dataPointConfiguration/upload',
}
let uploadApi = {
	device: '/equipmentConfiguration/downTemplate',
	sensor: '/sensorConfiguration/downTemplate',
	dataPoint: '/dataPointConfiguration/downTemplate',
}
let exportApi = {
	device: '/equipmentConfiguration/export',
	sensor: '/sensorConfiguration/export',
	dataPoint: '/dataPointConfiguration/export',
}
export default {
	name: 'Index',

	components: {
		ListTable,
		ListDialog,
		AddDevice,
		AddSensor,
		AddDataPoint,
		AddFailureMode,
		AddGuidanceDocument,
		ImportDialog,
	},

	props: {},
	mixins: [listTableMixin],
	data() {
		return {

			scale: 1, // 缩放比例
      isDragging: false, // 是否正在拖拽
      dragStartX: 0, // 拖拽开始时的X坐标
      dragStartY: 0, // 拖拽开始时的Y坐标
      elementX: 0, // 元素当前的X坐标
      elementY: 0, // 元素当前的Y坐标

			dialogTitle: '设备',
			tabName: 'device',
			curTabIndex: 0,
			importUrl: '',
			tabs: [
				{
					label: '设备',
					tabName: 'device',
					pageName: 'AddDevice',
				},
				{
					label: '传感器',
					tabName: 'sensor',
					pageName: 'AddSensor',
				},
				{
					label: '采集点',
					tabName: 'dataPoint',
					pageName: 'AddDataPoint',
				},
				{
					label: '失效模式',
					tabName: 'failureMode',
					pageName: 'AddFailureMode',
				},
				{
					label: '指导文件',
					tabName: 'guidanceDocument',
					pageName: 'AddGuidanceDocument',
				},
			],
			state: {
				searchParam: {
					search: '',
					type: ''
				},
				// 初始化默认的查询参数
				searchInitParam: {
					search: '',
					type: ''
				},
			},
			guidebookTypeOptions: [], // 指导文件类型
			sensorTypeOptions: [], // 传感器类型
			sensorIdOptions: [], // 传感器id下拉
			dataTypeOptins: [], // 数据类型
			dataPointTypeOptins: [], // 采集点类型
			deviceAllList: [], // 设备类型(子部件id下拉列表)
			// query: {
			// 	keyWord: '',
			// },
			api: {
				getApi: getDeviceList,
				addApi: addDevice,
				updateApi: updateDevice,
				delApi: deleteDevice,
			},
			headerConfigs: {
				device: [
					{ prop: 'sapFunctionalLocation', label: 'SAP设备功能位置' },
					{ prop: 'subPartId', label: '子部件id' },
					{ prop: 'subPartName', label: '子部件名称' },
					{ prop: 'handles', label: '操作', width: '150px' },
				],
				sensor: [
					{ prop: 'belong', label: '所属域' },
					{ prop: 'sensorId', label: '传感器id' },
					{ prop: 'sensorName', label: '传感器名称' },
					{
						prop: 'sensorType',
						label: '传感器类型',
						width: '200px',
						type: 'select',
						options: [],
					},
					{ prop: 'sapFunctionalLocation', label: 'SAP设备功能位置', width: '250px', },
					{ prop: 'subPartName', label: '子部件名称' },
					{ prop: 'subPartId', label: '子部件id' },
					{ prop: 'handles', label: '操作', width: '100px' },
				],
				dataPoint: [
					{ prop: 'dataPointId', label: '采集点id' },
					{
						prop: 'dataPointType',
						label: '采集点类型',
						type: 'select',
						width: '200px',
						options: [],
					},
					{ prop: 'sensorId', label: '传感器id' },
					{ prop: 'dataType', label: '数据类型', type: 'select', options: [] },
					{ prop: 'unit', label: '单位' },
					// { prop: 'rangeValue', label: '阈值范围' },
					{ prop: 'handles', label: '操作', width: '100px' },
				],
				failureMode: [
					{ 	
						prop: 'sensorType',
						label: '传感器类型',
						width: '200px',
						type: 'select',
						options: []
					},
					{ prop: 'failureModeDescription', label: '现象' },
					{ prop: 'failureModeName', label: '失效模式' },
					{ prop: 'repairMethod', label: '维修方式' },
					{ prop: 'handles', label: '操作', width: '100px' },
				],
				guidanceDocument: [
					{ 	
						prop: 'type',
						label: '指导文件类型',
						type: 'select',
						options: []
					},
					{ 	
						prop: 'sensorType',
						label: '传感器类型',
						type: 'select',
						options: []
					},
					{ prop: 'fileName', label: '文件名称' },
					{ prop: 'handles', label: '操作', width: '200px' },
				],
			},
			baseUrl: process.env.VUE_APP_BASE_API,
			name: null,
			previewDialogVisible: false,
			previewPdfPages: [],
			previewLoading: false,
		}
	},

	computed: {
    draggableStyle() {
      return {
        transform: `translate(${this.elementX}px, ${this.elementY}px) scale(${this.scale})`, // 应用缩放和位置变换
        transition: 'transform 0.2s' // 平滑过渡效果
      };
    }
  },

	mounted() {
		this.importUrl = '/device' + importApi[this.tabName]
		this.state.tableHeaders.splice(
			0,
			this.state.tableHeaders.length,
			...this.headerConfigs[this.tabName]
		)

		this.initMenu()
		this.search()

		this.$eventBus.$on('refreshOptions', () => {
			this.getSensorTypeOptions()
		})

		this.$eventBus.$on('pdfView', (data) => {
			this.pdfView(data)
		})

		this.$eventBus.$on('pdfDownLoad', (data) => {
			this.pdfDownLoads(data)
		})
	},

	methods: {

		// 处理鼠标滚轮事件
		// handleWheel(event) {
			
		// 	if (event.deltaY < 0) {
		// 		if (this.scale < 3) { // 设置最大缩放比例限制，可根据需要调整
    //     	this.scale += 0.2; // 每次放大25%
		// 		}
		// 	} else {
		// 		// 向下滚动，缩小
		// 		if (this.scale > 0.6) { // 设置最小缩放比例限制，可根据需要调整
		// 			this.scale -= 0.2; // 每次缩小25%
		// 		}
		// 	}
		// },


		startDrag(event) {
      this.isDragging = true;
      this.dragStartX = event.clientX - this.elementX; // 计算拖拽开始的偏移量
      this.dragStartY = event.clientY - this.elementY; // 计算拖拽开始的偏移量
      // document.addEventListener('mousemove', this.doDrag); // 监听鼠标移动事件以实现拖拽
      // document.addEventListener('mouseup', this.stopDrag); // 监听鼠标释放事件以停止拖拽
    },
    doDrag(event) {
      if (this.isDragging) {
        this.elementX = event.clientX - this.dragStartX; // 计算新的X坐标位置
        this.elementY = event.clientY - this.dragStartY; // 计算新的Y坐标位置
      }
    },
    stopDrag() {
      this.isDragging = false; // 设置不再拖拽状态
      document.removeEventListener('mousemove', this.doDrag); // 移除鼠标移动事件监听器
      document.removeEventListener('mouseup', this.stopDrag); // 移除鼠标释放事件监听器
    },

		initMenu(){
			if(this.tabName === 'guidanceDocument'){
				this.state.handles = [
				{
					type: 'pdfView',
					label: '预览',
					isShow: true,
				},
				{
					type: 'downLoad',
					label: '下载',
					isShow: true,
				}]
			}else{
				this.state.handles = []
			}
			this.state.handles.push({
				type: 'edit',
				label: '编辑',
				isShow: true,
			})
			this.state.handles.push({
				type: 'delete',
				label: '删除',
				isShow: true,
			})
		},

		async pdfDownLoads(row){
			let url = row.fileUrl
			let name = row.fileName
			if (!url) {
				this.$message.warning('文件未上传或无下载地址')
				return
			}
			// 用 axios 带 header 请求 PDF 文件
			const response = await axios.get(
				this.baseUrl + '/alarm/alarm/guidance/file/view/' + url,
				{
					responseType: 'blob',
					headers: {
						Authorization: 'Bearer ' + getToken()
					}
				}
			)
			const blob = response.data;
			const link = document.createElement('a');
			link.href = URL.createObjectURL(blob);
			link.download = name;
			link.click();
		},

		async pdfView(row){
			let url = row.fileUrl
			this.name = row.fileName
			if (!url) {
				this.$message.warning('文件未上传或无预览地址')
				return
			}
			this.previewLoading = true
			this.previewDialogVisible = true
			this.previewPdfPages = []
			try {
				// 用 axios 带 header 请求 PDF 文件
				const response = await axios.get(
					this.baseUrl + '/alarm/alarm/guidance/file/view/' + url,
					{
						responseType: 'arraybuffer',
						headers: {
							Authorization: 'Bearer ' + getToken()
						}
					}
				)
				const pdfData = response.data
				const pdf = await pdfjsLib.getDocument({ data: pdfData }).promise
				const pages = []
				for (let i = 1; i <= pdf.numPages; i++) {
					const page = await pdf.getPage(i)
					const viewport = page.getViewport({ scale: 1.2 })
					const canvas = document.createElement('canvas')
					const context = canvas.getContext('2d')
					canvas.height = viewport.height
					canvas.width = viewport.width
					await page.render({ canvasContext: context, viewport: viewport }).promise
					pages.push(canvas.toDataURL())
				}
				this.previewPdfPages = pages
			} catch (e) {
				console.error('PDF预览失败', e)
				this.$message.error('PDF预览失败')
			}
			this.previewLoading = false
		},

		handleTab(tab, event) {
			this.$nextTick(() => {
				this.state.pagination.total = 0
				this.dialogTitle = tab.label
				this.tabName = tab.name
				this.curTabIndex = tab.index
				this.state.tableHeaders.splice(
					0,
					this.state.tableHeaders.length,
					...this.headerConfigs[this.tabName]
				)
				this.changeApi(tab.name)
				this.state.searchParam.search = ''
				this.state.searchParam.type = ''
				this.state.pagination.current = 1
				this.initMenu()
				this.search()
			})
		},
		// 点击tab处理
		// handleTabClick(tab, index) {
		// 	this.dialogTitle = tab.label
		// 	this.tabName = tab.tabName
		// 	this.curTabIndex = index
		// 	this.state.tableHeaders.splice(
		// 		0,
		// 		this.state.tableHeaders.length,
		// 		...this.headerConfigs[this.tabName]
		// 	)
		// 	this.changeApi(tab.tabName)
		// 	this.state.searchParam.search = ''
		// 	this.search()
		// },
		changeApi(name) {
			this.api.getApi = apiMap.get[name]
			this.api.addApi = apiMap.add[name]
			this.api.updateApi = apiMap.update[name]
			this.api.delApi = apiMap.delete[name]

			this.importUrl = '/device' + importApi[this.tabName]
		},
		// 转换
		transformToCascaderData(data) {
			try {
				// 创建映射表：按sapFunctionalLocation分组
				const locationMap = {}

				data.forEach((item) => {
					const locationKey = item.sapFunctionalLocation

					// 初始化分组（如果不存在）
					if (!locationMap[locationKey]) {
						locationMap[locationKey] = {
							value: locationKey,
							label: locationKey,
							children: [],
						}
					}

					// 添加子节点（保留所有subPartId，不去重）
					locationMap[locationKey].children.push({
						value: item.subPartId,
						label: `${item.subPartName}(${item.subPartId})`,
						// 可扩展：保留原始数据中的其他字段
					})
				})

				// 转换为数组格式
				return Object.values(locationMap)
			} catch (err) {
				console.log('transformToCascaderData:', err)
			}
		},
		// 获取下拉类型
		getSensorTypeOptions() {
			if(this.tabName !== 'dataPoint' && this.tabName !== 'device') {
				getDeviceList({ current: 1, pageSize: -1, search: '' }).then((res) => {
					this.deviceAllList = []
					if (res.data.records.length) {
						this.deviceAllList = this.transformToCascaderData(res.data.records)
					}
				})
			}

			if(this.tabName == 'dataPoint') {
				getSensorList({ current: 1, pageSize: -1, search: '' }).then((res) => {
					this.sensorIdOptions = []
					if (res.data.records.length) {
						this.sensorIdOptions = res.data.records.map((item) => {
							return {
								value: item.sensorId,
								id: item.sensorId,
							}
						})
					}
				})

				getDictList({
					type: 'data_type',
					current: 1,
					size: -1,
				}).then((res) => {
					this.dataTypeOptins = res.data.records
					this.headerConfigs.dataPoint.forEach((item) => {
						if (item.prop === 'dataType') {
							item.options = res.data.records
						}
					})
				})

				getDictList({
					type: 'data_point_type',
					current: 1,
					size: -1,
				}).then((res) => {
					this.dataPointTypeOptins = res.data.records
					this.headerConfigs.dataPoint.forEach((item) => {
						if (item.prop === 'dataPointType') {
							item.options = res.data.records
						}
					})
				})
			}

			if(this.tabName == 'sensor' || this.tabName == 'failureMode' || this.tabName === 'guidanceDocument') {
				getDictList({
					type: 'sensor_type',
					current: 1,
					size: -1,
				}).then((res) => {
					this.sensorTypeOptions = res.data.records
					this.headerConfigs.sensor.forEach((item) => {
						if (item.prop === 'sensorType') {
							item.options = res.data.records
						}
					})
					this.headerConfigs.failureMode.forEach((item) => {
						if (item.prop === 'sensorType') {
							item.options = res.data.records
						}
					})
					this.headerConfigs.guidanceDocument.forEach((item) => {
						if (item.prop === 'sensorType') {
							item.options = res.data.records
						}
					})
				})
			}

			if(this.tabName === 'guidanceDocument'){
				getDictList({
					type: 'guidebook_type',
					current: 1,
					size: -1,
				}).then((res) => {
					this.guidebookTypeOptions = res.data.records
					this.headerConfigs.guidanceDocument.forEach((item) => {
						if (item.prop === 'type') {
							item.options = res.data.records
						}
					})
				})
			}
		},
		// 获取模板
		getImportTemplate() {
			exportExecl(
				{},
				`/device${uploadApi[this.tabName]}`,
				`${this.dialogTitle}模版`,
				'get'
			)
		},
		// 导出
		exportData() {
			exportExecl(
				{},
				`/device${exportApi[this.tabName]}`,
				`${this.dialogTitle}数据`,
				'get'
			)
		},
	},
}
</script>

<style lang="scss" scoped>
.el-tabs__header {
	display: flex;
	border-bottom: 1px solid #ddd;
}

.el-tabs__item {
	padding: 12px 20px;
	cursor: pointer;
	border-bottom: 2px solid transparent;
}

.el-tabs__item.is-active {
	color: #409eff;
	border-bottom-color: #409eff;
}
.index {
	width: 100%;
	height: calc(100vh - 70px);
	.el-tabs {
		// height: 100% !important;
	}
	.el-tab-pane {
		// height: 100% !important;
	}
	/deep/ .el-tabs__content {
		height: 0px !important;
		padding: 0;
		// height: calc(100% - 70px) !important;
	}
	.el-table__body-wrapper {
		// height: calc(100vh - 70px);
	}
	.tabs__content {
		height: calc(100vh - 120px) !important;
		padding: 15px;
		background-color: #fff;
	}
}
.table-button {
	margin: 20px 0;
	width: 100%;
	.add-btn {
		margin-right: auto;
	}
}

.el-dropdown-selfdefine {
	background-color: #004ea8;
	border-color: #004ea8;
	border-radius: 3px;
	color: #fff;
}

/deep/ .el-table__fixed-body-wrapper{
	top: 40px !important;
}
.preview-pdf{
	width: 100%;
	height: 500px;
  position: relative;
  // overflow: hidden; /* 确保放大时不超出容器 */
	.preview-pdf-pages{
		width: 100%;
		height: 500px;
		position: absolute; /* 使用绝对定位以便可以移动 */
		img{
			background-color: lightblue;
			cursor: move; /* 显示可移动的鼠标图标 */
			user-select: none;
			touch-action: none;
		}
		
	}
}
</style>
