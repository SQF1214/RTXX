<template>
	<!-- 报警处置 -->
	<div class="AlarmHandle">
		<div class="header flex">
			<div class="head_info flex">
				<div class="pic">
					<img v-if="imageUrl" :src="imageUrl" alt="logo" />
					<img v-else :src="defaultImg" alt="logo" />
				</div>
				<div class="content" :style="{'flex': alarmConfig.type=='071' ? 1 : 2}">
					<div class="alarm_head flex">
						<img :src="require('@/assets/imgs/alarmHead.png')" alt="logo" />
						<div class="title">报警基本信息</div>
					</div>
					<BaseInfo :basicInfo="basicInfo" />
				</div>
			</div>
			<div v-if="alarmConfig.type!='071'" class="head_echart" v-loading="chartLoading">
				<ChartView :basicInfo="basicInfo" :alarmConfig="alarmConfig" :metricData="metricData" />
			</div>
		</div>
		<div class="bottom flex" v-loading="processLoading">
			<div class="left">
				<div class="alarm_head flex">
					<img :src="require('@/assets/imgs/alarmHead.png')" alt="logo" />
					<div class="title">报警处置信息</div>
				</div>
				<div class="process">
					<div class="timeBox flex" v-for="(item,index) in activities" :key="index">
						<div v-if="index!==4" :class="[ (index < 4 && activities[index+1].process) ? 'boxline': 'dashline']">
						</div>
						<div class="timeL">
							<img v-if="item.process || index==0" :src="require('@/assets/imgs/done.png')" alt="logo" />
							<img v-else :src="require('@/assets/imgs/noDone.png')" alt="noDone" />
						</div>
						<div class="timeR" @click="changeActiveIndex(index)">
							<div :class="[ item.process ? 'isDone': 'processName']">{{item.name || item.userName || ''}}</div>
							<div :class="[index === currentActiveIndex ? 'activeContent': '','content']">
								<template v-if="item.process">
									<div class="form-flex" v-if="item.createTime">
										<div class="box">
											{{item.createTime}}
										</div>
										<div class="box" v-if="item.duration">
											<div class="label">持续时间：</div>
											<div class="val">{{item.duration}}</div>
										</div>
									</div>
									<div class=" form-flex" v-if="item.userName">
										<div class="box">
											<div class="label">人员：</div>
											<div class="val">{{ getName(item) }}</div>
										</div>
									</div>
								</template>
							</div>
						</div>
					</div>
				</div>
			</div>
			<div class="right">
				<template v-if="currentActiveIndex == 1">
					<el-form ref="ruleFormRef" disabled :model="activities[1]" label-width="auto" class="demo-ruleForm" status-icon>
						<div class="form-flex">
							<el-form-item label="确认人员" prop="mode">
								{{ getName(activities[1]) }}
							</el-form-item>
						</div>
						<div class="form-flex">
							<el-form-item label="确认说明" prop="closingInstructions">
								<el-input type="textarea" :rows="5" v-model="activities[1].description" placeholder="请添加确认备注说明"></el-input>
							</el-form-item>
						</div>
						<div class="form-flex" style="justify-content: center">
							<el-button type="primary" @click="handleProcess(1, '报警确认')">{{ activities[1].process ? '确认信息修改' : '报警通知确认'}}</el-button>
						</div>
					</el-form>
				</template>
				<template v-if="currentActiveIndex == 2">
					<el-form ref="ruleFormRef" disabled :model="activities[2]" label-width="auto" class="demo-ruleForm" status-icon>
						<div class="form-flex">
							<div class="uploadBox">
								<div class="download-box" v-for="(file,index) in activities[2].pictureUrlList" :key="index" @click="downImage(file)">
									<a :href="file.url" download class="full-link">
										<div class="file-left">
											<el-image @click.stop style="width:50px;height:50px;" v-if="file?.name?.includes('png') || file?.name?.includes('jpg') || file?.name?.includes('gif')" :src="file.imgUrl" :preview-src-list="[file.imgUrl]" alt="logo" />
											<img v-else style="width:50px;height:50px;" :src="preview" alt="logo" @click.stop="pdfPreview(file)" />
										</div>
										<div class="file-right">
											<div class="fileName">{{file.name}}</div>
											<div class="size">{{file.size/1000}} kb</div>
										</div>
									</a>
								</div>
							</div>
						</div>
						<div class="form-flex">
							<el-form-item label="处置过程" prop="closingInstructions">
								<el-input type="textarea" :rows="5" v-model="activities[2].description" placeholder="增加处置过程"></el-input>
							</el-form-item>
						</div>
						<div class="form-flex" style="justify-content: center">
							<el-button type="primary" @click="handleProcess(2, '报警处置')">保存</el-button>
						</div>
					</el-form>
				</template>
				<template v-if="currentActiveIndex == 4">
					<el-form ref="ruleFormRef" disabled :model="activities[4]" label-width="auto" class="demo-ruleForm" status-icon>
						<div class="form-flex">
							<el-form-item label="关闭人员" prop="mode">
								{{ getName(activities[4]) }}
							</el-form-item>
						</div>
						<div class="form-flex">
							<el-form-item label="失效模式" prop="mode">
								<el-select popper-class="customCascader" v-model="activities[4].failureModeId" placeholder="请选择">
									<el-option v-for="item in modeList" :key="item.id" :label="item.value" :value="item.id">
									</el-option>
								</el-select>
							</el-form-item>

						</div>
						<div class="form-flex">
							<div class="uploadBox">
								<div class="download-box" v-for="(file,index) in activities[4].pictureUrlList" :key="index" @click="downImage(file)">
									<a :href="file.url" download class="full-link">
										<div class="file-left">
											<el-image @click.stop style="width:50px;height:50px;" v-if="file?.name?.includes('png') || file?.name?.includes('jpg') || file?.name?.includes('gif')" :src="file.imgUrl" :preview-src-list="[file.imgUrl]" alt="logo" />
											<img v-else style="width:50px;height:50px;" :src="preview" alt="logo" @click.stop="pdfPreview(file)" />
										</div>
										<div class="file-right">
											<div class="fileName">{{file.name}}</div>
											<div class="size">{{file.size/1000}} kb</div>
										</div>
									</a>
								</div>
							</div>
						</div>
						<div class="form-flex">
							<el-form-item label="关闭说明" prop="closingInstructions">
								<el-input type="textarea" :rows="5" v-model="activities[4].description" placeholder="问题根本原因、建议后续工作项等补充"></el-input>
							</el-form-item>
						</div>
						<div class="form-flex" style="justify-content: center">
							<el-button type="primary" @click="handleProcess(4)">关闭报警</el-button>
						</div>
					</el-form>
				</template>
			</div>
		</div>
		<el-dialog
			:title="pdfName"
			:visible.sync="previewDialogVisible"
			width="60%"
			append-to-body
		>
			<div v-if="previewLoading" style="text-align:center;padding:40px 0;">
				<el-spinner type="circle" />
				<div>加载中...</div>
			</div>
			<div v-else>
				<div v-if="previewPdfPages.length">
					<img v-for="(img, idx) in previewPdfPages" :key="idx" :src="img" style="width:100%;margin-bottom:10px;" />
				</div>
				<div v-else style="text-align:center;color:#999;">暂无内容</div>
			</div>
		</el-dialog>
	</div>
</template>

<script>
import * as pdfjsLib from 'pdfjs-dist/es5/build/pdf'
import pdfWorker from 'pdfjs-dist/es5/build/pdf.worker.entry'

pdfjsLib.GlobalWorkerOptions.isEvalSupported = false // 关闭 eval 支持（防止漏洞）
// 配置 PDF.js worker 路径（关键！）
pdfjsLib.GlobalWorkerOptions.workerSrc = `//cdnjs.cloudflare.com/ajax/libs/pdf.js/${pdfjsLib.version}/pdf.worker.min.js`
import { getToken } from '@/utils/auth'
import { queryDeviceMetrics, getDetail, getSkuData } from '@/api/alert/currentAlert'
import { detailConfiguration } from '@/api/alert/alertConfig'
import { getTimeDifference } from '@/utils'
import { getDeviceList, getfailureModeList, getSensorList } from '@/api/config/dataConfig'
import axios from 'axios'
import { mapGetters } from 'vuex'
import moment from 'moment'
import BaseInfo from '../components/BaseInfo'
import ChartView from '../components/ChartView'
export default {
	name: 'AlarmHandle',
	components: {BaseInfo,ChartView},
	computed: {
		...mapGetters(['name', 'userId']),
	},
	data() {
		return {
			pdfName: null,
			previewDialogVisible: false,
			previewPdfPages: [],
			previewLoading: false,
			preview: require('@/assets/imgs/preview.png'),
			defaultImg: require('@/assets/imgs/noPic.png'),
			baseUrl: process.env.VUE_APP_BASE_API,
			uploadHeader: null,
			basicInfo: {
				area: '',
				equipmentName: '',
				equipmentPartName: '',
				subPartName: '',
				time: '',
				duration: '',
				triggerData: '',
				range: '',
			},
			pictureUrl: '',
			chartRef: '',
			currentActiveIndex: null,

			findIndex: null,
			activities: [
				{
					name: '系统报警',
					operate: 1,
					userId: '',
					userName: '',
					failureModeId: '',
					process: '',
					description: '',
					pictureUrl: '',
					pictureUrlList: [],
					duration: '',
					createTime: '',
					updateTime: '',
					color: '#004EA8',
					icon: 'el-icon-check',
					noDoneIcon: 'el-icon-check',
				},
				{
					name: '报警确认',
					operate: 2,
					userId: '',
					userName: '',
					failureModeId: '',
					process: '',
					description: '',
					pictureUrl: '',
					pictureUrlList: [],
					duration: '',
					createTime: '',
					updateTime: '',
					color: '#004EA8',
					icon: 'el-icon-check',
				},
				{
					name: '报警处置',
					operate: 3,
					userId: '',
					userName: '',
					failureModeId: '',
					process: '',
					description: '',
					pictureUrl: '',
					pictureUrlList: [],
					duration: '',
					createTime: '',
					updateTime: '',
					color: '#004EA8',
					icon: 'el-icon-check',
				},
				{
					name: '报警恢复',
					operate: 4,
					userId: '',
					userName: '',
					failureModeId: '',
					process: '',
					description: '',
					pictureUrl: '',
					pictureUrlList: [],
					duration: '',
					createTime: '',
					updateTime: '',
					color: '#004EA8',
					icon: 'el-icon-check',
				},
				{
					name: '报警关闭',
					operate: 5,
					userName: '',
					failureModeId: '',
					process: '',
					description: '',
					pictureUrl: '',
					pictureUrlList: [],
					duration: '',
					createTime: '',
					updateTime: '',
					color: '#004EA8',
					icon: 'el-icon-check',
				},
			],
			ruleForm: {
				mode: '', // 失效模式
				closingInstructions: '', // 关闭说明
				// plant: '', // 工厂
				fileList: [
					{
						name: 'food.jpeg',
						url: 'https://fuss10.elemecdn.com/3/63/4e7f3a15429bfda99bce42a18cdd1jpeg.jpeg?imageMogr2/thumbnail/360x360/format/webp/quality/100',
					},
					{
						name: 'food2.jpeg',
						url: 'https://fuss10.elemecdn.com/3/63/4e7f3a15429bfda99bce42a18cdd1jpeg.jpeg?imageMogr2/thumbnail/360x360/format/webp/quality/100',
					},
				],
			},
			alarmConfig: {},
			imageUrl: null,
			alarmLogId: null,
			modeList: [],
			chartLoading: false,
			processLoading: false,
			metricData: []
		}
	},

	props: {
		detailData: {
			type: Object,
			default: () => ({}),
		},
	},

	async mounted() {
		this.uploadHeader = {
			Authorization: 'Bearer ' + getToken(),
		}
		const queryData = JSON.parse(this.$route.query.data)
		this.disabled = this.$route.query.disabled === 'true'
		this.alarmLogId = queryData.alarmLogId
		if(!queryData.row){
			const { data} = await getAlertById({alarmLogId: Number(this.alarmLogId)})
			this.basicInfo = data
		}else{
			this.basicInfo = queryData.row
		}
		this.basicInfo.createTime = moment(
			new Date(this.basicInfo.createTime)
		).format('YYYY-MM-DD HH:mm:ss')
		this.basicInfo.allTime = getTimeDifference(
			new Date(this.basicInfo.createTime),
			new Date()
		)
		this.basicInfo.alarms = []
		const alarmDataJson = JSON.parse(this.basicInfo.alarmData)
		if (alarmDataJson && typeof alarmDataJson === 'object') {
			if(this.basicInfo.alarmName.includes('振动')){
				this.basicInfo.alarms.push({
				  key: 'vibration',
				  label: '',
				  value: alarmDataJson['result1'] + ' ' + alarmDataJson['result2'] + ' ' + alarmDataJson['result3']
				})
				this.basicInfo.description = `一般报警：${alarmDataJson['alarm1']}; 严重报警:${alarmDataJson['alarm2']}`
			}else{
				Object.keys(alarmDataJson).forEach((item) => {
					this.basicInfo.alarms.push({
						key: item,
						label: this.nameFormat(item),
						value: alarmDataJson[item],
					})
				})
			}
		}
		this.getAlarmConfig(this.basicInfo.alarmConId)
	},

	beforeUnmount() {
    if (this.imageUrl) URL.revokeObjectURL(this.imageUrl); // 组件销毁时释放内存
  },

	methods: {

		async downImage(file) {
			try {
				const response = await axios.get(
					this.baseUrl + '/alarm/alarm/guidance/file/view/' + file.value,
					{
						headers: {
							Authorization: `Bearer ${getToken()}`, // 携带 Token
						},
						responseType: 'blob', // 接收二进制数据
					}
				)

				const blob = new Blob([response.data])
				if ('download' in document.createElement('a')) {
					// 非IE下载
					const elink = document.createElement('a')
					elink.download = file.name // 命名下载名称
					elink.style.display = 'none'
					elink.href = URL.createObjectURL(blob) // 表示一个指定的file对象或Blob对象
					document.body.appendChild(elink)
					elink.click() // 点击触发下载
					URL.revokeObjectURL(elink.href) // 释放URL 对象
					document.body.removeChild(elink)
				}
			} catch (error) {
				console.error('图片加载失败', error)
			}
		},

		async pdfPreview(file) {
			let url = null
			if(file.value){
				url = file.value
				this.pdfName = file.name
			}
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

		getName(item){
			if(item.userName){
				return item.userName?.includes('@')? item.userName.split('@')[0]:item.userName
			}else{
				return this.name
			}
		},

		nameFormat(item){
			switch(item){
				case 'sku':
					return 'SKU'
				case 'potNumber':
					return '锅号'
				case 'currentEnergy':
					return '当前能耗'
				case 'avgEnergy':
					return '近30日平均能耗'
				default:
					return item
			}
		},

		getDev() {
			getDeviceList({
				current: 1,
				pageSize: 100,
				search: '',
			}).then((res) => {
				if (
					res &&
					res.data &&
					res.data.records &&
					res.data.records.length > 0
				) {
					const data = res.data.records.filter((item) => {
						return this.alarmConfig.subPartId === item.subPartId
					})
				}
			})
		},

		async loadImage(url) {
			try {
				const response = await axios.get(
					this.baseUrl + '/alarm/alarm/guidance/file/view/' + url,
					{
						headers: {
							Authorization: `Bearer ${getToken()}`, // 携带 Token
						},
						responseType: 'blob', // 接收二进制数据
					}
				)

				const blob = new Blob([response.data])
				return URL.createObjectURL(blob) // 生成临时 URL
			} catch (error) {
				console.error('图片加载失败', error)
				return null
			}
		},

		// 获取报警配置
		getAlarmConfig(alarmConfigId) {
			this.chartLoading = true
			detailConfiguration(alarmConfigId).then((res) => {
				this.alarmConfig = res.data
				this.getDev()
				this.getOptions()
				if (this.alarmLogId) {
					this.getProcess()
				}
			}).catch(()=>{
				this.chartLoading = false
			})
		},

		async getChartData(alarmDetail, data){
			// 获取开始时间
			let startTime 
			//  041 采集故障根据设置的采集故障周期往前推
			//  061 SKU能耗报警特殊处理不往前推
			//  其它报警开始时间都往前推20分钟
			if(this.alarmConfig.type == '041' && this.alarmConfig.alarmConfigurationDetailsList?.length > 0){
					startTime = moment(
						new Date(
							new Date(this.basicInfo.createTime).getTime() - (8 * 60 * 60 * 1000) - Number(this.alarmConfig.alarmConfigurationDetailsList[0].threshold) * 60 * 1000
						)
					).format('YYYY-MM-DDTHH:mm:ss')
			}else if(this.alarmConfig.type == '061'){
					startTime = moment(
						new Date(
							new Date(this.basicInfo.createTime).getTime() - (60 * 1000)
						)
					).format('YYYY-MM-DDTHH:mm:ss')
			}else {
				startTime = moment(
						new Date(
							new Date(this.basicInfo.createTime).getTime() - (8 * 60 * 60 * 1000) - (20 * 60 * 1000)
						)
					).format('YYYY-MM-DDTHH:mm:ss')
			}

			// 获取结束时间
			const endTime = this.basicInfo?.recoveryTime ? this.basicInfo.recoveryTime : null // 获取恢复时间
			let metricData = []
			// getSkuData
			// 061 SKU能耗报警特殊处理
			if(this.alarmConfig.type == '061'){
				const { data } = await getSkuData({
					fromTime: new Date(startTime).getTime(),
					toTime: endTime ? new Date(endTime).getTime() + (60 * 1000) : new Date().getTime(),
					from: 0,
					size: 500,
					orderBy:"timestamp",
    			order:"ASC"
				}).catch(()=>{
					this.chartLoading = false
				})
				let chartData = []
				this.chartLoading = false
				if(data.length > 0){	
					data.forEach(item=>{
						chartData.push({
							dateTime: moment(new Date(item.timestamp)).format('YYYY-MM-DD HH:mm:ss'),
							value: item.energy,
							sku: item.sku,
							potNumber: item.potNumber,
						})
					})
				}
				this.metricData = [chartData]
				return
			}

			for (const item of data) {
				const { data } = await queryDeviceMetrics(this.chooseMetric(item.dataPointId), {
					metric: item.dataPointId,
					sortAscending: true,
					current: 1,
					pageSize: 10000,
					startTime: startTime,
					endTime: endTime ? moment(new Date(new Date(endTime).getTime() - (8 * 60 * 60 * 1000))).format('YYYY-MM-DDTHH:mm:ss') : moment(new Date(
							new Date().getTime() - (8 * 60 * 60 * 1000)
						)).format('YYYY-MM-DDTHH:mm:ss')
				}).catch(()=>{
					this.chartLoading = false
				})
				metricData.push(data)
			}
			this.chartLoading = false
			if(metricData.length > 0){
				this.metricData = metricData
			}
		},

		// 获取chartdata
		initChartData(alarmDetail) {
			if (
				alarmDetail &&
				alarmDetail.alarmConfigurationDetailsList &&
				alarmDetail.alarmConfigurationDetailsList.length > 0
			) {
				this.getChartData(alarmDetail, alarmDetail.alarmConfigurationDetailsList)
			}
		},

		chooseMetric(metric) {
			if (metric.includes('Electricity') || metric.includes('STEAM') || metric.includes('-CA-')) { 
				return 'device_metrics_electricity'
			} else if (metric.includes('Pressure') || metric.includes('PH') || metric.includes('Current') || metric.includes('ELE-CAB') || metric.includes('Hydraulic')) {
				return 'device_metrics'
			} else if(metric.includes('Laydown-Temp') || metric.includes('Takeaway-Temp') || metric.includes('Temp-FL')){ 
				return 'es-mixer_metric'
			}else{
				return 'device_metrics'
			}
		},

		getOptions() {
			if(this.alarmConfig?.alarmConfigurationDetailsList?.length>0){
				//获取传感器
				getSensorList({
					current: 1,
					pageSize: -1,
					search: this.alarmConfig.alarmConfigurationDetailsList[0].sensorId
				}).then(async res=>{
					if(res?.data?.records?.length>0){
						this.pictureUrl = res.data.records[0].pictureUrl
						if (this.pictureUrl) {
							const data = await this.loadImage(this.pictureUrl)
							if(data){
								this.imageUrl = data
								this.$forceUpdate()
							}
						}
						getfailureModeList({
								sensorType: res.data.records[0].sensorType,
								search: '',
								current: 1,
								pageSize: -1,
							}).then((res) => {
								this.modeList = res.data.records.map((item) => {
									return {
										value: item.failureModeName,
										id: item.failureModeId,
									}
								})
							})
					}
				})
			}
		},

		getProcess() {
			this.processLoading = true
			getDetail({
				alarmLogId: this.alarmLogId,
			}).then((res) => {
				const data = res.data
				res.data.forEach((item, index) => {
					this.activities.forEach(act => {
						if (act.operate == item.process) {
							act.userId = item.userId
							act.userName = item.userName
							act.failureModeId = item.failureModeId
							act.process = item.process
							act.description = item.description
							act.pictureUrl = item.pictureUrl
							act.duration = item.duration
							act.createTime = item.createTime
							act.updateTime = item.updateTime
							act.id = item.id
							act.alarmLogId = item.alarmLogId
							act.pictureUrlList = item.pictureUrlList
							if(act.pictureUrlList && act.pictureUrlList.length > 0){
								act.pictureUrlList.forEach(async (item, index) => {
									const data = await this.loadImage(item.value)
									act.pictureUrlList[index].imgUrl = data
								})
							}
						}
					})
				})
				this.initChartData(this.alarmConfig)
				this.changeActiveIndex(4)
				this.processLoading = false
			}).catch(()=>{
				this.processLoading = false
			})
		},

		changeActiveIndex(index) {
			if(index==0 || index==3){
				return
			}
			this.currentActiveIndex = index
		},
	},
}
</script>

<style lang="scss" scoped>
.levelBox1,
.levelBox2 {
	display: inline-block;
	padding: 0px 10px;
	font-weight: 500;
	line-height: 20px;
	border-radius: 10px;
	background: rgba(246, 134, 33, 0.2);
	color: #f68621;
	margin-left: -10px;
}
.levelBox2 {
	background: rgba(220, 54, 46, 0.2);
	color: #dc362e;
}
.AlarmHandle {
	width: 100%;
	height: 100%;
	.top{
		background-color: #FFF;
		border-bottom: 1px #D9D9D9 solid;
		position: relative;
		h3{
			margin:0;
			padding: 20px 15px;
			font-size: 16px;
			color: #333333;
		}
		.return-btn{
			position: absolute;
			right: 15px;
			top: 15px;
			z-index: 2;
		}
	}
	.header {
		background-color: #fff;
		border-radius: 0 0 10px 10px;
		padding: 20px 20px;
		display: flex;
	}
	.head_info {
		flex: 3;
		display: flex;
		.pic {
			flex: 1;
			height: 100%;
			width: 180px;
			border-radius: 10px;
			img {
				width: 100%;
				height: 100%;
				max-height: 520px;
				border-radius: 10px;
			}
		}
		.content {
			flex: 2;
			margin: 0 24px;
			.main {
				height: calc(100% - 35px);
				background: rgba(0, 78, 168, 0.03);
				border-radius: 8px 8px 8px 8px;
				margin-top: 20px;
				padding: 20px;
				display: flex;
				flex-direction: column;
				justify-content: space-around;
			}
			.main-info {
				display: flex;
				flex: 1;

				.label {
					font-weight: 400;
					font-size: 14px;
					width: 110px;
					margin-right: 5px;
					color: #555555;
					// margin-bottom: 15px;
				}
				.value {
					font-weight: 500;
					font-size: 14px;
					color: #333333;
					font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
				}
			}
		}
	}
	.head_echart {
		flex: 2;
		text-align: center;
		// margin-left: 30px;
		border-left: 1px dashed #d9d9d9;
		.chart_content {
			width: 100%;
			height: 348px;
		}
	}
	.bottom {
		margin-top: 20px;
		border-radius: 10px;
		padding: 20px 20px;
		height: 508px;
		background: #ffffff;
		.left {
			width: 400px;
			overflow: auto;
			margin-right: 20px;
			&::-webkit-scrollbar{
				display: none;
			}
			.process {
				margin-top: 24px;
			}
			.timeBox {
				// align-items: center;
				padding-bottom: 10px;
				position: relative;
				.boxline {
					content: '';
					position: absolute;
					top: 18px;
					left: 10px;
					right: 0;
					bottom: 0;
					z-index: 0;
					width: 2px;
					height: calc(100% - 16px);
					background-color: #bbc3cf;
				}
				.dashline {
					content: '';
					position: absolute;
					top: 18px;
					left: 10px;
					right: 0;
					bottom: 0;
					z-index: 0;
					// margin: auto;
					width: 2px;
					height: calc(100% - 16px);
					background-image: linear-gradient(
						to bottom,
						#cacaca 50%,
						transparent 50%
					);
					background-size: 100% 8px; /* 控制虚线间隔 */
				}
				img {
					width: 20px;
					height: 20px;
					z-index: 99;
					position: relative;
				}
				.timeR {
					width: 500px;
					margin-left: 4px;
					cursor: pointer;
					.isDone {
						font-weight: 400;
						font-size: 14px;
						color: #333333;
					}
					.processName {
						font-weight: 400;
						font-size: 14px;
						color: #999999;
					}
					.content {
						padding: 10px;
						margin-top:10px;
					}
					.activeContent {
						background: rgba(0, 78, 168, 0.03);
						border-radius: 8px 8px 8px 8px;
					}
					.box {
						display: flex;
						flex: 1;
						font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
						font-weight: 500;
						line-height: 28px;
						font-size: 14px;
						color: #333333;
						.label {
							font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
							font-weight: 400;
							font-size: 14px;
							color: #666666;
						}
					}
				}
			}
		}
		.right {
			flex: 2;
			padding: 20px;
			border-left: 1px dashed #D9D9D9;
			.el-form-item {
				width: 100%;
			}
			.form-flex {
				flex-wrap: wrap;
			}
			.uploadBox {
				flex: 1 0 100%;
				padding-left: 70px;
				margin-bottom: 20px;
				display: flex;
				flex-wrap: wrap;
				.download-box {
					position: relative;
					width: 200px;
					height: 60px;
					background: #ffffff;
					box-shadow: 1px 1px 2px 0px rgba(9, 53, 120, 0.06),
						2px 2px 16px 0px rgba(118, 145, 185, 0.2),
						2px 2px 6px 0px rgba(47, 130, 255, 0.08);
					border-radius: 8px 8px 8px 8px;
					display: flex;
					align-items: center;
					margin-right: 18px;
					cursor: pointer;
					.file-left {
						margin-right: 10px;
					}
					.delete-icon {
						width: 20px;
						height: 20px;
						position: absolute;
						right: 10px;
						background-image: url(~@/assets/imgs/sucess.png);
						background-repeat: no-repeat;
						background-position: center;
						background-size: cover;
						color: black;
						border-radius: 50%;
						text-align: center;
						line-height: 24px;
						cursor: pointer;

						/* 初始隐藏 */
						opacity: 1;
						transition: opacity 0.3s; /* 平滑过渡效果 */
					}
				}
				/* 鼠标悬停时显示 */
				.download-box:hover .delete-icon {
					opacity: 1;
					background-image: url(~@/assets/imgs/done.png);
				}
				.full-link {
					position: absolute;
					top: 0;
					left: 0;
					width: 100%;
					height: 100%;
					text-decoration: none;
					color: transparent; /* 隐藏文字 */
					padding: 12px;
					display: flex;
					align-items: center;
					.fileName {
						font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
						font-weight: 400;
						font-size: 12px;
						color: #31373d;
					}
					.size {
						margin-top: 5px;
						font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
						font-weight: 400;
						font-size: 10px;
						color: #bbbdbf;
					}
				}
			}
		}
	}
}
</style>
