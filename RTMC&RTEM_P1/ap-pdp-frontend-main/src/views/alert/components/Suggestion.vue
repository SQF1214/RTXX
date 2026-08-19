<template>
	<!-- 处置建议 -->
	<div class="Suggestion" v-loading="loading">
		<el-form :inline="true" class="search">
			<el-form-item>
				<el-date-picker v-model="timeRange" type="daterange" :picker-options="pickerOptions" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" @change="getSuggestionList">
				</el-date-picker>
			</el-form-item>
		</el-form>
		<div class="header flex">
			<div class="head_echart">
				<div class="alarm_head flex">
					<img :src="require('@/assets/imgs/alarmHead.png')" alt="logo" />
					<div class="title">该系统历史失效模式分布</div>
				</div>
				<div id="pieChart" v-if="pieData.length>0" class="chart_content" />
				<div class="nodata" v-else>
					<h3>无数据</h3>
				</div>
			</div>
			<div class="progress" v-if="pieData.length>0">
				<div class="progress-box flex" v-for="(item,index) in progressList" :key="index">
					<div class="iconWrap flex-center">
						{{index+1}}
					</div>
					<div class="content">
						<div class="info">
							<div class="main-info">
								<span class="label">失效模式:</span>
								<span class="value">{{item.failureModeName}}</span>
							</div>
							<div class="main-info" style="margin: 0 10px">
								<span class="label">现象描述:</span>
								<span class="value">{{item.failureModeDescription}}</span>
							</div>
							<div class="main-info">
								<span class="label">维修处置详情:</span>
								<span class="value">{{item.repairMethod}}</span>
							</div>
						</div>
						<div class="val">
							<span class="value">{{item.failureCount}}</span><span> / {{ failureModeAll }}</span>
						</div>
						<div class="progressContent">
							<el-progress :percentage="(failureModeAll!=0?item.failureCount/failureModeAll: 0)*100" :show-text="false" color="#004EA8"></el-progress>
						</div>
					</div>
				</div>
			</div>
			<div class="progress" v-else>
				<h3>无数据</h3>
			</div>
		</div>
		<div class="bottom">
			<div class="alarm_head flex">
				<img :src="require('@/assets/imgs/alarmHead.png')" alt="logo" />
				<div class="title">该系统最近 5 次报警记录</div>
			</div>
			<div class="query">
				<el-form :inline="true" :model="state.searchParam" style="padding-bottom:10px">
					<el-form-item label="失效模式" style="font-family: 'Barlow-Regular', Arial, Helvetica, sans-serif;">
						<el-select style="width:250px" clearable v-model="state.searchParam.failureMode" placeholder="请选择失效模式" @change="getAlarm">
							<el-option v-for="item in progressList" :key="item.failureModeId" :label="item.failureModeName" :value="item.failureModeId">
							</el-option>
						</el-select>
					</el-form-item>
				</el-form>
			</div>

			<!-- 表格 -->
			<div class="main-box">
				<ListTable formName="dataConfig" @handleRowClick="handleRowClick" :tableData="state.tableData" :tableHeaders="state.tableHeaders" :handles="state.handles" :loading="state.loading">
					<template v-slot:level="{value}">
						<div class="flex-center">
							<div class="levelBox1" v-if="value ==1">一般</div>
							<div class="levelBox2" v-else>严重</div>
						</div>
					</template>
					<template v-slot:failureModeId="{value}">
						{{ getModeName(value) }}
					</template>
				</ListTable>
			</div>
		</div>
	</div>
</template>

<script>
import { getDictList } from '@/api/system'
import ListTable from '@/components/CommonTable/index'
import listTableMixin from '@/mixins/listTable.js'
import { getSuggestion, getAlarmList } from '@/api/alert/currentAlert'
import { getSensorList } from '@/api/config/dataConfig'
import { detailConfiguration } from '@/api/alert/alertConfig'
const SYSTEM_MAP = [
  { keys: ['PH'], name: 'PH水系统' },
  { keys: ['TOP EXTRUDR'], name: '上挤出机机头' },
  { keys: ['BOTTOM EXTRUDR'], name: '下挤出机机头' },
  { keys: ['LOWER EXTRUDR'], name: '中下挤出机机头' },
  { keys: ['MIDDLE EXTRUDR'], name: '中上挤出机机头' },
  { keys: ['EXTRUDR', 'EXTRUDER'], name: '挤出机机头' },
  { keys: ['CA'], name: 'CA系统' },
  { keys: ['MOTOR'], name: '电机系统' },
	{ keys: ['CONVEYOR'], name: '传送带系统' },
  { keys: ['BODY'], name: '密炼机系统' }
]
export default {
	name: 'Suggestion',
	components: {
		ListTable,
	},
	mixins: [listTableMixin],
	data() {
		return {
			timeRange: [new Date(new Date(new Date().getTime() - 30 * 24 * 60 * 60 * 1000).setHours(0, 0, 0, 0)), new Date(new Date().setHours(23, 59, 59, 999))],
			pickerOptions: {
					shortcuts: [
					{
						text: '当天',
						onClick(picker) {
							const start = new Date()
							start.setHours(0, 0, 0) // 00:00:00

							const end = new Date()
							end.setHours(23, 59, 59) // 23:59:59

							picker.$emit('pick', [start, end])
						},
					},

					// 本周快捷选项（周一到周日）
					{
						text: '本周',
						onClick(picker) {
							const end = new Date()
							const start = new Date()

							// 计算周一（getDay() 返回 0-6，0 是周日）
							start.setDate(end.getDate() - end.getDay() + 1)
							start.setHours(0, 0, 0)

							// 计算周日
							end.setDate(end.getDate() + (7 - end.getDay()))
							end.setHours(23, 59, 59)

							picker.$emit('pick', [start, end])
						},
					},
				],
			},
			loading: false,
			chartRef: '',
			pieData: [],
			sensorTypeOptions: [], // 传感器类型
			failureModeAll: 0,
			progressList: [],
			state: {
				searchParam: {
					failureMode: '',
				},
				// 初始化默认的查询参数
				searchInitParam: {
					failureMode: '',
				},
				tableHeaders: [
					{ prop: 'level', label: '级别', slot: true, width: 80 },
					{ prop: 'alarmLogId', label: '报警编号', width: 50 },
					{ prop: 'alarmName', label: '报警名称'},
					{ prop: 'equipmentName', label: '设备名称', width: 120},
					{
						prop: 'equipmentPartName',
						label: '部件名称'
					},
					{
						prop: 'subPartName',
						label: '子部件名称'
					},
					{ prop: 'failureModeId', label: '失效模式', slot: true, width: 200 },
					
					// { prop: 'status', label: '持续时间', slot: true, width: 80 },
					{ prop: 'userName', label: '处置人员', width: 80 },
					{ prop: 'createTime', label: '发生时间', width: 150},
					{ prop: 'updateTime', label: '关闭时间', width: 150 },
					// { prop: 'handles', label: '操作', width: 50},
				],
				handles: [
					{
						type: 'view',
						label: '详情',
						isShow: true,
					},
				],

				alarmDetail: null,
				alarmConfig: null
			},
		}
	},

	mounted() {
		
		this.getOptions()
		const queryData = JSON.parse(this.$route.query.data)
		this.alarmDetail = queryData.row
		this.getAlarm()
		this.getAlarmConfig(this.alarmDetail.alarmConId)
		window.onsize = ()=>{
			this.chartRef && this.chartRef.resize()
		}
	},

	beforeDestroy() {
		window.onsize = null
		this.chartRef && this.chartRef.dispose()
	},

	methods: {

		// 获取报警配置
		getAlarmConfig(alarmConfigId) {
			this.loading = true
			detailConfiguration(alarmConfigId).then((res) => {
				this.alarmConfig = res.data
				this.getSuggestionList()
			}).catch(()=>{
				this.chartLoading = false
			})
		},

		getModeName(val){
			const data = this.progressList.filter(item=>item.failureModeId == val)
			return data?.length > 0 ? data[0].failureModeName: ''
		},

		// 获取报警
		getAlarm(){
			getAlarmList({
				subPartName: this.alarmDetail.subPartName,
				status: 4,
				current: 1,
				pageSize: 5,
				failureModeId: this.state.searchParam.failureMode
			}).then(res=>{
				this.state.tableData = res.data.records
			})
		},

		// 统计失效模式总和
		calcTotal(data){
			let num = 0
			data.forEach(item=>{
				num+=item.failureCount 
			})
			this.failureModeAll = num
		},

		getSuggestionList(){
			if(this.alarmConfig?.alarmConfigurationDetailsList?.length>0){
					//获取传感器
					getSensorList({
						current: 1,
						pageSize: -1,
						search: this.alarmConfig.alarmConfigurationDetailsList[0].sensorId
					}).then(res=>{
						if(res?.data?.records?.length>0){
							getSuggestion({
								startTime: this.timeRange[0],
								endTime: this.timeRange[1],
								sensorType: res.data.records[0].sensorType
							}).then(res=>{
								this.pieData = res.data.pieData
								this.progressList = res.data.listData
								this.calcTotal(this.progressList)
								this.loading = false
								if(this.pieData.length > 0){
									this.initChart()
								}
							}).catch(()=>{
								this.loading = false
							})
						}
						
					}).catch(()=>{
						this.loading = false
					})
			}else{
				this.loading = false
			}
		
		},

		handleRowClick(row, type) {
			const obj = JSON.stringify({
				row: row,
				alarmLogId: row.alarmLogId
			})
			window.open(`${window.location.origin}#/alert/historyAlertDetail?data=${obj}&disabled=true`);
		},

		getSystemName(name) {
      if (!name) return '默认系统'
      const upper = String(name).toUpperCase()
      for (const item of SYSTEM_MAP) {
        if (item.keys.some(k => upper.includes(k))) {
          return item.name
        }
      }
      return '默认系统'
    },

		initChart() {
			const self = this
			let legendTop = '22%'
			let pieTop = '170px'
			if(this.progressList.length < 4){
				legendTop = '30%'
				pieTop = '140px'
			}
			this.$nextTick(()=>{
				if (this.chartRef) {
          this.chartRef.dispose(); // 如果之前有实例，先释放它
        }
				this.chartRef = this.$echarts.init(document.getElementById('pieChart'))
				let data = this.pieData
				let color = [
					'#004EA8',
					'rgba(0, 78, 168, 0.70)',
					'rgba(0, 78, 168, 0.50)',
					'rgba(0, 78, 168, 0.30)',
					'rgba(0, 78, 168, 0.10)',
				]
				let option = {
					color: color,
					title: {
						// text: self.getSystemName(self.alarmDetail.subPartName),
						// subtext: '失效模式',
						left: '20%',
						top: '140px', // 调整垂直位置
						textStyle: {
							fontSize: 16,
							color: '#333',
							fontWeight: 'bold',
						},
						subtextStyle: {
							// 子标题样式
							color: '#666', // 字体颜色
							fontSize: 14, // 字号
							lineHeight: 20, // 行高
						},
					},
					tooltip: {
						trigger: 'item',
						// backgroundColor: 'rgba(0,0,0,0.5)',
						color: '#333333',
						formatter: function (params) {
							return `${params.marker}  <span>${params.data['name']}  ${params['percent']}%</span>`
						},
					},
					legend: {
						orient: 'vertical',
						icon: 'circle',
						left: '0',
						top: legendTop,
						itemWidth: 14,
						itemGap: 20,
						textStyle: {
							rich: {
								a: {
									color: '#333333',
									fontSize: 14,
									padding: [0, 10, 0, 0],
								},
								b: {
									color: '#004EA8',
									fontSize: 14,
									padding: [0, 10, 0, 10],
									fontWeight: 500,
								},
							},
						},
						formatter: function (name) {
							if(name){
								// 获取饼图数据
								const data = option.series[0].data
								// 计算总和
								const total = data.reduce((sum, item) => sum + item.value, 0)
								// 查找当前数据项
								const target = data.find((item) => item.name === name)
								return `{a| ${name}}{b| ${total == 0 ? 0 : ((target.value / total) * 100).toFixed(
									0
								)}%}`
							}
						},
					},
					series: [
						{
							name: '',
							type: 'pie',
							radius: ['80px', '110px'],
							center: ['70%', pieTop],
							avoidLabelOverlap: true,
							label: {
								position: 'center',
								formatter: `{a|${self.getSystemName(self.alarmDetail.subPartName)}}\n{b|失效模式}`,  // 多行文本
								rich: {
									a: { fontSize: 16, color: '#333333' },
									b: { fontSize: 14, color: '#666666', padding: [5, 0] }
								}
							},
							itemStyle: {
								borderRadius: 5, // 圆角半径
								borderWidth: 2, // 边框宽度（间隙效果）
								borderColor: '#fff', // 边框颜色（通常设为背景色）
							},
							labelLine: {
								show: false,
							},

							data: data,
						}
					],
				}

				this.chartRef.setOption(option)

				// 窗口变化时自适应
				window.addEventListener('resize', this.chartRef.resize)
			})
			
		},

		getOptions() {
			getDictList({
				type: 'sensor_type',
				current: 1,
				size: -1,
			}).then((res) => {
				this.sensorTypeOptions = res.data.records
			})
		},
		
		handleRemove(file, fileList) {
			console.log(file, fileList)
		},
		handlePreview(file) {
			console.log(file)
		},
	},
}
</script>

<style lang="scss" scoped>
.Suggestion {
	width: 100%;
	overflow-y: scroll;
	margin-bottom: 20px;
	.search{
		margin-top: 20px;
	}
	.main-box{
		height: 300px;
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
	.header {
		background-color: #fff;
		border-radius: 0 0 10px 10px;
		padding: 20px 20px 10px 20px;
		display: flex;
		.progress {
			flex: 1;
			justify-content: center;
			align-items: center;
			h3{
				font-family: 14px;
				color: #999999;
				margin: 63px auto;
				text-align: center;
			}
			.progress-box {
				// height: 80px;
				background: rgba(0, 78, 168, 0.03);
				border-radius: 8px 8px 8px 8px;
				padding: 10px 0;
				margin-bottom: 5px;
				.iconWrap {
					color: #fff;
				}
			}
			.iconWrap {
				flex-basis: 20px;
				height: 20px;
				background: #004ea8;
				border-radius: 0px 4px 4px 0px;
				margin-right: 20px;
			}
			.content {
				flex: 1;

				.main-info {
					display: inline-block;
					// margin: 10px 0;
					.label {
						font-weight: 400;
						font-size: 12px;

						white-space: nowrap; /* 防止文字换行 */
						margin-right: 5px;
					}
					.value {
						font-weight: 500;
						font-size: 12px;
						font-family: "Barlow-Medium", Arial, Helvetica, sans-serif;
						color: #333333;
						flex: 1;
					}
				}
				.val {
					.value {
						font-weight: bold;
						font-size: 20px;
						color: #004ea8;
					}
				}

				.progressContent{
					width: 95%;
				}
			}
		}
	}
	.head_echart {
		flex: 1;
		text-align: center;
		.chart_content {
			width: 100%;
			// height: calc(100% - 10px);
			height: 304px;
		}
		.nodata{
			h3{
				font-family: 14px;
				color: #999999;
				margin: 50px auto;
				text-align: center;
			}
		}
	}
	.bottom {
		margin-top: 20px;
		background-color: #fff;
		border-radius: 10px;
		padding: 20px;
		position: relative;
		.alarm_head {
			margin-bottom: 20px;
		}
		.query {
			position: absolute;
			right: 20px;
			top: 20px;
		}
	}
}
</style>
