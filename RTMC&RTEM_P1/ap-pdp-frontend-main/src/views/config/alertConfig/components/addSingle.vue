<!-- 新增/编辑设备 -->
<template>
	<div class="addForm">
		<el-form ref="ruleFormRef" :model="ruleForm" :rules="rules" label-width="auto" class="demo-ruleForm" status-icon>
			<div class="form-flex">
				<el-form-item label="报警名称" prop="name">
					<el-input v-model="ruleForm.name" placeholder="输入报警名称" />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="是否多级" prop="isMultilevel">
					<el-select popper-class="customCascader" @change="clearThreshold" v-model="ruleForm.isMultilevel" placeholder="请选择" style="width: 100%;">
						<el-option v-for="item in isMultiList" :key="item.id" :label="item.value" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex" v-if="ruleForm.isMultilevel === false">
				<el-form-item label="报警级别" prop="level">
					<el-select popper-class="customCascader" @change="clearThreshold" v-model="ruleForm.level" placeholder="报警级别" style="width: 100%;">
						<el-option v-for="item in alarmListOptions" :key="item.id" :label="item.value" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="是否激活" prop="isEnabled">
					<el-select popper-class="customCascader" v-model="ruleForm.isEnabled" placeholder="请选择" style="width: 100%;">
						<el-option v-for="item in isActiveList" :key="item.id" :label="item.value" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="子部件id" prop="subPartId">
					<el-cascader :props="{emitPath:false}" popper-class="customCascader" v-model="ruleForm.subPartId" :options="deviceAllList" :show-all-levels="false" placeholder="请选择子部件id" style="width: 100%;" @change="changeSubPartId"></el-cascader>
				</el-form-item>
			</div>
			<div>
				<el-form-item>
					<el-tabs v-model="collectTab" type="border-card" class="demo-tabs">
						<el-tab-pane :label="item.title" :name="item.title" v-for="(item, index) in alarmConfigurationDetailsList" :key="index">
							<template v-if="item.title === collectTab">
								<el-form-item label="传感器">
									<el-select popper-class="customCascader" v-model="item.sensorId" placeholder="请选择传感器" style="width: 100%;" @change="sensorIdChange(item.sensorId, index)">
										<el-option v-for="item in sensorIdOptions" :key="item.id" :label="item.id" :value="item.id">
										</el-option>
									</el-select>
								</el-form-item>
								<el-form-item label="采集项">
									<el-select popper-class="customCascader" v-model="item.dataPointId" placeholder="请选择采集项" style="width: 100%;">
										<el-option v-for="item in sensorTypeOptions" :key="item.id" :label="item.value" :value="item.id">
										</el-option>
									</el-select>
								</el-form-item>
								<el-form-item label="比较方式">
									<el-select popper-class="customCascader" v-model="item.trend" placeholder="请选择" style="width: 100%;" @change="changeTrend">
										<el-option v-for="item in compareTypeList" :key="item" :label="item" :value="item">
										</el-option>
									</el-select>
								</el-form-item>
								<!-- <el-form-item label="阈值">
									<el-input v-model.number="item.threshold" placeholder="请输入阈值" type="number" />
								</el-form-item> -->
								<template v-if="ruleForm.isMultilevel || ruleForm.level === '1'">
									<el-form-item label="一般报警阈值" v-if="['in', 'out'].includes(item.trend)">
										<el-input v-model.number="item.thresholdStart" placeholder="请输入起始阈值" type="number" style="width: 45%" @input="item.thresholdStart = validateNumber($event)" />
										-
										<el-input v-model.number="item.thresholdEnd" placeholder="请输入截止阈值" type="number" style="width: 45%" @input="item.thresholdEnd = validateNumber($event)" />
									</el-form-item>
									<el-form-item label="一般报警阈值" v-else>
										<el-input v-model.number="item.threshold" placeholder="请输入阈值" type="number" @input="item.threshold = validateNumber($event)" />
									</el-form-item>
								</template>

								<template v-if="ruleForm.isMultilevel || ruleForm.level === '2'">
									<el-form-item label="严重报警阈值" v-if="['in', 'out'].includes(item.trend)">
										<el-input v-model.number="item.threshold2Start" placeholder="请输入起始阈值" type="number" style="width: 45%" @input="item.threshold2Start = validateNumber($event)" />
										-
										<el-input v-model.number="item.threshold2End" placeholder="请输入截止阈值" type="number" style="width: 45%" @input="item.threshold2End = validateNumber($event)" />
									</el-form-item>
									<el-form-item label="严重报警阈值" v-else>
										<el-input v-model.number="item.threshold2" placeholder="请输入阈值" type="number" @input="item.threshold2 = validateNumber($event)" />
									</el-form-item>
								</template>
							</template>
						</el-tab-pane>
					</el-tabs>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="报警恢复时长" prop="alarmRecoveryTime">
					<el-input v-model.number="ruleForm.alarmRecoveryTime" placeholder="请输入报警恢复时长" type="number" @input="ruleForm.alarmRecoveryTime = validateNumber1($event)">
						<template #suffix>
							<span>分钟</span>
						</template>
					</el-input>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="报警通知策略" prop="noticeConfigurationId">
					<el-select popper-class="customCascader" v-model="ruleForm.noticeConfigurationId" placeholder="请选择" style="width: 100%;">
						<el-option v-for="item in noticeAllList" :key="item.noticeConfigurationId" :label="item.noticeConfigurationName" :value="item.noticeConfigurationId">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="备注" prop="description">
					<el-input v-model="ruleForm.description" placeholder="请输入备注" type="textarea" :autosize="{ minRows: 3, maxRows: 3 }" />
				</el-form-item>
			</div>
			<h3>报警收敛规则</h3>
			<div class="form-flex">
				<el-form-item label="收敛周期" prop="convergenceDuration">
					<el-input v-model.number="ruleForm.convergenceDuration" placeholder="请输入报警收敛周期" type="number" @input="ruleForm.convergenceDuration = validateNumber1($event)">
						<template #suffix>
							<span>分钟</span>
						</template>
					</el-input>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="报警次数" prop="convergenceCount">
					<el-input v-model.number="ruleForm.convergenceCount" placeholder="请输入报警收敛次数" type="number" @input="ruleForm.convergenceCount = validateNumber1($event)">
						<template #suffix>
							<span>次</span>
						</template>
					</el-input>
				</el-form-item>
			</div>
		</el-form>
	</div>
</template>
<script>
import { validateSensorId, validateNumber, validateNumber1 } from '@/utils/validate'
import {
	getListBySensorId,
	detailConfiguration,
} from '@/api/alert/alertConfig.js'
import { mapGetters } from 'vuex'
export default {
	data() {
		return {
			oldData: null,
			validateNumber: validateNumber,
			validateNumber1: validateNumber1,
			ruleForm: {
				name: '', // 报警名称
				level: '', // 报警级别
				subPartId: '', // 子部件id
				alarmConfigurationDetailsList: [], // 采集项
				// isUp: '1',
				isEnabled: true,
				alarmRecoveryTime: 10,
				noticeConfigurationId: null,
				convergenceDuration: null,
				convergenceCount: null,
				isMultilevel: false,
				type: '',
			},
			// 表单规则
			rules: {
				isMultilevel: [{
					required: true,
					message: '是否多级不能为空',
					trigger: 'change',
				}],
				isEnabled: [
					{
						required: true,
						message: '激活状态不能为空',
						trigger: 'change',
					},
				],
				name: [
					{
						required: true,
						message: '请输入报警名称',
						trigger: 'blur',
					},
				],
				level: [
					{
						required: true,
						message: '请选择报警级别',
						trigger: 'change',
					},
				],
				subPartId: [
					{
						required: true,
						message: '子部件id不能为空',
						trigger: 'change',
					},
				],
				alarmRecoveryTime: [{
					required: true,
					message: '报警恢复时长不能为空',
					trigger: 'input',
				}],
				noticeConfigurationId: [{
					required: true,
					message: '报警通知策略不能为空',
					trigger: 'change',
				}]
			},
			alarmListOptions: [
				{ id: '1', value: '一般报警' },
				{ id: '2', value: '严重报警' },
			], // 报警级别
			sensorTypeOptions: [],
			collectTab: '采集值1',
			compareTypeList: ['in', 'out', '<', '<=', '=', '>=', '>'],
			alarmConfigurationDetailsList: [
				{
					title: (this.lan=='zh'?'采集值':'Collected Value') + 1,
					sensorId: '',
					dataPointId: '',
					trend: '',
					thresholdStart: null,
					thresholdEnd: null,
					threshold: null,
					threshold2Start: null,
					threshold2End: null,
					threshold2: null,
				},
			],
			isActiveList: [
				{
					id: true,
					value: '是',
				},
				{
					id: false,
					value: '否',
				},
			],
			isMultiList: [
				{
					id: true,
					value: '是',
				},
				{
					id: false,
					value: '否',
				},
			],
		}
	},
	props: {
		dialogVisible: {
			type: Boolean,
			default: false,
		},
		deviceAllList: {
			type: Array,
			default: () => [],
		},
		noticeAllList: {
			type: Array,
			default: () => [],
		},
		formData: {
			type: Object,
			default: () => ({}),
		},
		formType: {
			// 表单类型： 新增、编辑
			type: String,
			default: 'add',
		},
		tabName: {
			type: String,
			default: '',
		},
		type: {
			type: String,
			default: '',
		},
		sensorIdOptions: {
			type: Array,
			default: () => [],
		},
	},
	computed: {
    ...mapGetters([
      'lan'
    ])
  },
	watch: {
		dialogVisible: {
			handler(val) {
				this.ruleForm = {
					type: this.type,
					name: '', // 报警名称
					subPartId: '', // 子部件id
					subPartName: '', // 子部件名称
					// isUp: '1',
					isEnabled: true,
					isMultilevel: true,
					description: '', // 备注说明
				} // 重置
				setTimeout(() => {
					this.resetForm()
				})
				if (val && this.formType === 'edit') {
					detailConfiguration(this.formData.alarmConId).then((res) => {
						if (res.data) {
							this.oldData = res.data
							this.ruleForm = {
								alarmConId: this.formData.alarmConId,
								type: res.data.type,
								name: res.data.name,
								subPartId: res.data.subPartId,
								subPartName: res.data.subPartName,
								isMultilevel: res.data.isMultilevel,
								description: res.data.description,
								convergenceDuration: res.data.convergenceDuration,
								convergenceCount: res.data.convergenceCount,
								isEnabled: res.data.isEnabled,
								alarmRecoveryTime: res.data.alarmRecoveryTime,
								noticeConfigurationId: res.data.noticeConfigurationId,
								level: res.data.level,
								alarmConfigurationDetailsList:
									res.data.alarmConfigurationDetailsList.map((item, index) => ({
										title: (this.lan=='zh'?'采集值':'Collected Value') + (index + 1),
										sensorId: item.sensorId,
										dataPointId: item.dataPointId,
										trend: item.trend,
										thresholdStart: item.threshold.includes('-')
											? item.threshold && item.threshold.split('-')[0]
											: null,
										thresholdEnd: item.threshold.includes('-')
											? item.threshold && item.threshold.split('-')[1]
											: null,
										threshold: item.threshold,
										threshold2Start: (item.threshold2 && item.threshold2.includes('-'))
											? item.threshold2 && item.threshold2.split('-')[0]
											: null,
										threshold2End: (item.threshold2 && item.threshold2.includes('-'))
											? item.threshold2 && item.threshold2.split('-')[1]
											: null,
										threshold2: item.threshold2,
									})),
							}
							this.alarmConfigurationDetailsList =
								this.ruleForm.alarmConfigurationDetailsList
							this.changeSubPartId(this.ruleForm.subPartId, true)
							this.$forceUpdate()
						}
					})
				}
			},
			deep: true,
			immediate: true,
		}
	},

	mounted() {
		this.collectTab = (this.lan=='zh'?'采集值':'Collected Value') + 1
	},

	methods: {

		clearThreshold(){
			this.alarmConfigurationDetailsList.forEach((item) => {
				item.threshold2 = null
				item.threshold = null
			})
		},

		// 切换trend 清空start end
		changeTrend(){
			this.alarmConfigurationDetailsList.forEach((item) => {
			  item.thresholdStart = null
				item.thresholdEnd = null
				item.threshold2Start = null
				item.threshold2End = null
			})
		},

		// 根据子部件id获取传感器列表
		changeSubPartId(val, nochange) {
			if (!val || !val.length) return
			if (!nochange) {
				this.alarmConfigurationDetailsList.forEach((item) => {
					item.sensorId = ''
					item.dataPointId = ''
				})
			}
			this.sensorTypeOptions = []
			this.$emit('fetchListBySubPartId', val)
		},
		// 根据传感器获取采集点列表
		sensorIdChange(val, index) {
			this.alarmConfigurationDetailsList[index].dataPointId = ''
			getListBySensorId({
				sensorId: val,
			}).then((res) => {
				this.sensorTypeOptions = []
				if (res.data.length) {
					this.sensorTypeOptions = res.data.map((item) => {
						return {
							value: item.dataPointId,
							id: item.dataPointId,
						}
					})
				}
			})
		},

	  checkThreshold: (item, type, start, end, single) => {
      if (['in', 'out'].includes(item.trend)) {
        if (!item[start] || !item[end]) return false;
      } else {
        if (!item[single]) return false;
      }
      return true;
    },

		checkForm(data) {
			const notify = () => {
				this.$notify({
					title: '警告',
					message: '请完善采集值的配置',
					type: 'warning',
				});
			};
			for (const item of data) {
				if (!item.sensorId || !item.dataPointId || !item.trend) {
					notify();
					return true;
				}
				// 一般报警
				if ((this.ruleForm.isMultilevel || this.ruleForm.level == 1) &&
					!this.checkThreshold(item, 'normal', 'thresholdStart', 'thresholdEnd', 'threshold')) {
					notify();
					return true;
				}
				// 严重报警
				if ((this.ruleForm.isMultilevel || this.ruleForm.level == 2) &&
					!this.checkThreshold(item, 'serious', 'threshold2Start', 'threshold2End', 'threshold2')) {
					notify();
					return true;
				}
			}
			// 判断两个数据存在一个，则另一个必须存在
			if((this.ruleForm.convergenceDuration && !this.ruleForm.convergenceCount) || (!this.ruleForm.convergenceDuration && this.ruleForm.convergenceCount)){
				this.$notify({
					title: '警告',
					message: '请完善报警收敛规则',
					type: 'warning',
				})
				return true;
			}

			return false;
		},

		submitForm(formEl = this.$refs.ruleFormRef) {
			const self = this
			if (!formEl) return
			if (this.checkForm(this.alarmConfigurationDetailsList)) {
				return
			}
			return new Promise((resolve) => {
				formEl.validate((valid) => {
					if (valid) {
						this.ruleForm.alarmConfigurationDetailsList =
							this.alarmConfigurationDetailsList.map((item) => ({
								sensorId: item.sensorId,
								dataPointId: item.dataPointId,
								trend: item.trend,
								threshold: item.thresholdStart
									? item.thresholdStart + '-' + item.thresholdEnd
									: item.threshold,
								threshold2: item.threshold2Start
									? item.threshold2Start + '-' + item.threshold2End
									: item.threshold2,
							}))
						this.ruleForm.alarmConId = this.formData.alarmConId
						this.ruleForm.type = this.type
						const obj = {
							oldData: this.oldData,
							ruleForm: this.ruleForm,
							formType: this.formType,
							id: this.formType === 'edit' ? this.formData.id : '',
						}
						resolve(obj)
					} else {
						console.log('error submit!')
					}
				})
			})
		},
		resetForm() {
			if (this.$refs.ruleFormRef) {
				// this.$refs.ruleFormRef.resetFields()
				this.alarmConfigurationDetailsList = [
					{
						title: (this.lan=='zh'?'采集值':'Collected Value') + 1,
						sensorId: '',
						dataPointId: '',
						trend: '',
						thresholdStart: '',
						thresholdEnd: '',
						threshold: '',
						threshold2Start: '',
						threshold2End: '',
						threshold2: ''
					},
				]
				this.$refs.ruleFormRef.clearValidate()
			}
		},
	},
}
</script>
<style lang="scss" scoped>
.addForm {
	.el-form-item {
		width: 100%;
	}
}
.listDialog {
	/deep/ .el-dialog__body {
		border-top: 1px solid #dcdfe6;
		border-bottom: 1px solid #dcdfe6;
	}
}
/deep/ .el-dialog__headerbtn {
	font-size: 20px;
}
.noTitleDialog {
	/deep/ .el-dialog__body {
		border: 0;
	}
	/deep/ .el-dialog__header {
		padding: 0;
	}
}
.dialog-footer {
	button {
		width: 86px;
	}
}
.tab-area {
	width: 100%;
	height: 180px;
	.el-form-item__label-wrap {
		margin-left: 0;
	}
}
</style>

