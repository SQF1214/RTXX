<template>
	<!-- 当前报警 -->
	<div class="index">
		<!-- 头部报警 -->
		<div class="alarmTop">
			<div class="alarm">
				<div class="left" @click="showData('2', '')">
					<div class="label" :class="{'active': state.currentLevel == '2'}">严重报警</div>
					<div class="value" style="color:#DC362E">{{alarmCount.alarmLevelSerious || 0}}</div>
				</div>
				<div class="right" @click="showData('1', '')">
					<div class="label" :class="{'active': state.currentLevel == '1'}">一般报警</div>
					<div class="value" style="color:#F68621">{{alarmCount.alarmLevelCommon || 0}}</div>
				</div>
			</div>
			<div class="handle">
				<div class="left" @click="showData('', '1')">
					<div class="label" :class="{'active': state.currentStatus == '1'}">待确认</div>
					<div class="value" style="color:#FEDB00">{{alarmCount.alarmConfirmedNo || 0}}</div>
				</div>
				<div class="center" @click="showData('', '2')">
					<div class="label" :class="{'active': state.currentStatus == '2'}">处理中</div>
					<div class="value" style="color:#004EA8">{{alarmCount.alarmConfirmedYes || 0}}</div>
				</div>
				<div class="right" @click="showData('', '3')">
					<div class="label" :class="{'active': state.currentStatus == '3'}">待关闭</div>
					<div class="value" style="color:#8DC63F">{{alarmCount.alarmCloseNo || 0}}</div>
				</div>
			</div>
		</div>
		<div class="mainContent">
			<!-- 查询 -->
			<div class="form-flex form-wrap gap-4 items-center">
				<el-form :inline="true" :model="state.searchParam" class="demo-form-inline">
					<el-form-item>
						<el-input v-model="state.searchParam.search" type="input" placeholder="关键字模糊搜索" @input="handleSearch" />
					</el-form-item>
					<el-form-item>
						<el-select style="width:270px" v-model="state.searchParam.area" placeholder="请选择区域" @change="changeArea">
							<el-option v-for="item in areaOptions" :key="item.id" :label="item.value" :value="item.id">
							</el-option>
						</el-select>
					</el-form-item>
					<el-form-item >
						<el-select style="width:270px" :disabled="!state.searchParam.area" v-model="state.searchParam.equipmentName" placeholder="请选择设备名称" @change="changeEquipmentName">
							<el-option v-for="item in equipmentNameOptions" :key="item.id" :label="item.value" :value="item.id">
							</el-option>
						</el-select>
					</el-form-item>
					<el-form-item>
						<el-select style="width:270px" :disabled="!state.searchParam.equipmentName" v-model="state.searchParam.equipmentPartName" placeholder="请选择部件名称" @change="changeEquipmentPartName">
							<el-option v-for="item in equipmentPartNameOptions" :key="item.id" :label="item.value" :value="item.id">
							</el-option>
						</el-select>
					</el-form-item>
					<el-form-item>
						<el-select style="width:300px" :disabled="!state.searchParam.equipmentPartName" v-model="state.searchParam.subPartName" placeholder="请选择子部件名称">
							<el-option v-for="item in subPartNameOptins" :key="item.id" :label="item.value" :value="item.id">
							</el-option>
						</el-select>
					</el-form-item>
					<el-form-item>
						<el-date-picker v-model="state.searchParam.time" type="daterange" :picker-options="pickerOptions" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" value="yyyy-MM-dd" value-format="yyyy-MM-dd">
						</el-date-picker>
					</el-form-item>
					<el-form-item>
						<el-button class="query-btn" type="primary" icon="el-icon-search" @click="handleSearch()">查询</el-button>
						<el-button type="primary" icon="el-icon-refresh-right" @click="handleReset()">重置</el-button>
					</el-form-item>
					<el-form-item>
						<div class="autoRefresh">
							<div class="label">是否开启自动刷新</div>
							<el-switch v-model="autoRefreshValue" active-color="#004EA8" inactive-color="#999999" @change="changeRefresh">
							</el-switch>
						</div>
					</el-form-item>
				</el-form>
			</div>
			<!-- 表格 -->
			<div class="main-box">
				<ListTable formName="dataConfig" @handleRowClick="handleRowClick" :tableData="state.tableData" :tableHeaders="state.tableHeaders" :loading="state.loading">
					<template v-slot:level="{value}">
						<div class="flex-center">
							<div class="levelBox1" v-if="value ==1">一般</div>
							<div class="levelBox2" v-else>严重</div>
						</div>
					</template>
					<template v-slot:userName="{value}">
						{{ value ? value.split('@')[0] : '' }}
					</template>
					<template v-slot:status="{value}">
						<div class="statusBox" style="color:#FEDB00" v-if="value ==1">
							<div class="dot" style="background-color: #FEDB00;"></div>待确认
						</div>
						<div class="statusBox" style="color:#004EA8" v-else-if="value ==2">
							<div class="dot" style="background-color: #004EA8;"></div>处理中
						</div>
						<div class="statusBox" style="color:#8DC63F" v-else-if="value ==3">
							<div class="dot" style="background-color: #8DC63F;"></div>待关闭
						</div>
						<div class="statusBox" v-else-if="value ==4">
							<div class="dot"></div>已关闭
						</div>
					</template>
				</ListTable>
			</div>
			<!-- 分页 -->
			<div class="pagination" v-if="state.isPageable">
				<el-pagination background layout="->,total, sizes, prev, pager, next, jumper" :page-size="state.pagination.pageSize" :page-sizes="state.pagination.pageSizes" :current-page="state.pagination.current" :total="state.pagination.total" @size-change="handleSizeChange" @current-change="handleCurrentChange">
				</el-pagination>
			</div>
		</div>

	</div>
</template>

<script>
import { getCount, getCondition, getAlarmList as getApi } from '@/api/alert/currentAlert'
import ListTable from '@/components/CommonTable/index'
import listTableMixin from '@/mixins/listTable.js'
import dictMap from '@/assets/lang/dict.js'
import { mapGetters } from 'vuex'
export default {
	name: 'index',

	components: {
		ListTable,
	},
	mixins: [listTableMixin],
	data() {
		return {
			api: {
				getApi
			},
			areaOptions: [], // 区域下拉
			equipmentNameOptions: [], // 设备下拉
			equipmentPartNameOptions: [], // 部件下拉
			subPartNameOptins: [], // 子部件下拉
			state: {
				searchParam: {
					search: '',
					area: '',
					equipmentName: '',
					equipmentPartName: '',
					subPartName: '',
					level: '',
					status: '',
					time: '',
					startTime: '',
					endTime: '',
				},
				// 初始化默认的查询参数
				searchInitParam: {
					area: '',
					equipmentName: '',
					equipmentPartName: '',
					subPartName: '',
					level: '',
					status: '',
					time: '',
					startTime: '',
					endTime: '',
				},
				tableHeaders: [
					{ prop: 'alarmLogId', label: '报警编号', width: 80 },
					{ prop: 'level', label: '级别', slot: true, width: 80 },
					{ prop: 'status', label: '状态', slot: true, width: 120 },
					{ prop: 'alarmName', label: '报警名称', width: 250 },
					{ prop: 'equipmentName', label: '设备名称', width: 120},
					{
						prop: 'equipmentPartName',
						label: '部件名称',
						width: 150
					},
					{
						prop: 'subPartName',
						label: '子部件名称',
						width: 200
					},
					{ prop: 'userName', label: '人员', slot: true, width: 140 },
					{ prop: 'alarTime', label: '报警时间' },
					{ prop: 'createTime', label: '传感器触发时间' },
				],
				currentLevel: '',
				currentStatus: '',
			},
			autoRefreshValue: true,
			timer: null,
			alarmCount: {
				alarmConfirmedNo: '',
				alarmConfirmedYes: '',
				alarmLevelCommon: '',
				alarmLevelSerious: '',
				alarmCloseNo: '',
			},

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
		}
	},

	activated(){
		this.changeRefresh(true)
		this.getConditionList()
	},

	deactivated(){
		// 组件销毁前清除定时器
		if (this.timer) {
			clearInterval(this.timer);
			this.timer = null;
		}
	},

	computed: {
		...mapGetters(['lan']),
	},

	watch: {
		'state.searchParam.time'(val) {
			if (val?.length) {
				this.state.searchParam.startTime = val[0]
				this.state.searchParam.endTime = val[1]
			} else {
				this.state.searchParam.startTime = ''
				this.state.searchParam.endTime = ''
			}
		},
	},

	methods: {

		getCountTotal(){
			getCount(this.state.searchParam).then((res) => {
				if (res.data) {
					this.alarmCount = Object.assign(this.alarmCount, res.data)
				}
			})
		},

		showData(level, status){
			this.state.currentLevel = level
			this.state.currentStatus = status
			if(level){
				this.state.searchParam.level = level
				this.state.searchParam.status = ''
			}
			if(status){
				this.state.searchParam.level = ''
				this.state.searchParam.status = status	
			}
			this.search()
		},

		handleSearch() {
			this.search()
			getCount(this.state.searchParam).then((res) => {
				if (res.data) {
					this.alarmCount = Object.assign(this.alarmCount, res.data)
				}
			})
		},
		handleReset() {
			this.reset()
			getCount(this.state.searchParam).then((res) => {
				if (res.data) {
					this.alarmCount = Object.assign(this.alarmCount, res.data)
				}
			})
		},
		getConditionList(params = { sign: 'AREA' }) {
			getCondition(params).then((res) => {
				this.areaOptions = res.data.map((item) => {
					return {
						id: item,
						value: dictMap[item][this.lan] || item
					}
				})
			})
		},

		handleRowClick(row){
			const obj = JSON.stringify({
				row: row,
				alarmLogId: row.alarmLogId
			})
			this.$router.push({
				name: 'currentAlertDetail', // 使用命名路由
				query: {
					data: obj
				},
			})
		},

		changeRefresh(val) {
			if (val) {
				// 立即执行一次
				this.search()
				this.getCountTotal()

				// 设置定时器（每分钟执行一次）
				this.timer = setInterval(() => {
					this.search()
					this.getCountTotal()
				}, 60000) // 60000 毫秒 = 1 分钟
			} else {
				clearInterval(this.timer)
				this.timer = null
			}
		},
		changeArea(val) {
			this.equipmentNameOptions = []
			this.equipmentPartNameOptions = []
			this.subPartNameOptins = []
			this.state.searchParam.equipmentName = ''
			this.state.searchParam.equipmentPartName = ''
			this.state.searchParam.subPartName = ''
			getCondition({
				sign: 'EQUIPMENT',
				area: val,
			}).then((res) => {
				this.equipmentNameOptions = res.data.map((item) => {
					return {
						id: item,
						value: dictMap[item][this.lan] || item,
					}
				})
			})
		},
		changeEquipmentName(val) {
			this.equipmentPartNameOptions = []
			this.subPartNameOptins = []
			this.state.searchParam.equipmentPartName = ''
			this.state.searchParam.subPartName = ''
			getCondition({
				sign: 'EQUIPMENTPART',
				area: this.state.searchParam.area,
				equipmentName: val,
			}).then((res) => {
				this.equipmentPartNameOptions = res.data.map((item) => {
					return {
						id: item,
						value: dictMap[item][this.lan] || item,
					}
				})
			})
		},
		changeEquipmentPartName(val) {
			this.subPartNameOptins = []
			this.state.searchParam.subPartName = ''
			getCondition({
				sign: 'SUBPART',
				area: this.state.searchParam.area,
				equipmentName: this.state.searchParam.equipmentName,
				equipmentPartName: val,
			}).then((res) => {
				
				this.subPartNameOptins = res.data.map((item) => {
					return {
						id: item,
						value: dictMap[item][this.lan] || item,
					}
				})
			})
		},
	},

	beforeDestroy() {
		// 组件销毁前清除定时器
		if (this.timer) {
			clearInterval(this.timer);
			this.timer = null;
		}
	}
}
</script>

<style lang="scss" scoped>
.index {
	width: 100%;
	height: calc(100vh - 70px);
	.mainContent {
		height: calc(100% - 170px);
		background-color: #fff;
		border-radius: 10px;
		padding: 20px 10px;
		.autoRefresh {
			display: flex;
			align-items: center;
			.label {
				margin: 0 10px;
			}
		}
	}
	.alarmTop {
		height: 140px;
		display: flex;
		margin-bottom: 20px;
		.alarm {
			flex: 2;
			margin-right: 23px;
		}
		.handle {
			flex: 3;
		}
		.alarm,
		.handle {
			background-color: #fff;
			display: flex;
			align-items: center;
			justify-content: space-around;
			border-radius: 10px;
			.line {
				transform: rotate(90deg);
				background: linear-gradient(
						90deg,
						#ffffff,
						rgba(0, 78, 168, 0.8),
						#ffffff
					)
					0 0 / 10px 2px repeat-x;
				height: 2px; /* 控制虚线高度 */
				width: 82px; /* 控制虚线长度 */
			}
			.label {
				// margin-top: 21px;
				
				font-size: 26px;
				color: rgba(0, 0, 0, 0.5);
				font-weight: bold;
				margin-bottom: 10px;
				font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
				&.active{
					color: #000000;
					position: relative;
					&::before {
						position: absolute;
						content: '';
						display: block;
						bottom: -10px;
						margin-left: 40%;
						width: 20%;
						height: 3px;
						background-color: #000000;
						margin-top: 10px;
					}
				}
			}
			.value {
				font-size: 40px;
				font-weight: bold;
				font-family: 'Barlow-Bold', Arial, Helvetica, sans-serif;
			}
			.left, .center{
				border-right: 2px dashed rgba(0, 78, 168, 0.8);
			}
			.left,
			.right,
			.center {
				text-align: center;
				flex: 1;
				cursor: pointer;
			}
		}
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
	.statusBox {
		display: flex;
		align-items: center;
		justify-content: left;
		.dot {
			width: 8px;
			height: 8px;
			border-radius: 50%;
			margin-right: 10px;
			opacity: 0.5;
		}
		font-weight: 800;
	}
}
</style>
