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
					<el-select popper-class="customCascader" v-model="ruleForm.isMultilevel" placeholder="是否多级" style="width: 100%;">
						<el-option v-for="item in isMultiList" :key="item.id" :label="item.value" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex" v-if="!ruleForm.isMultilevel">
				<el-form-item label="报警级别" prop="isMultilevel">
					<el-select popper-class="customCascader" v-model="ruleForm.level" placeholder="报警级别" style="width: 100%;">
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

			<div class="form-flex tab-area">
				<el-form-item prop="">
					<el-tabs v-model="collectTab" type="border-card" class="demo-tabs">
						<el-tab-pane :label="item.title" :name="item.title" v-for="(item, index) in alarmConfigurationDetailsList" :key="item.title">
							<template v-if="item.title === collectTab">
								<el-form-item label="传感器" prop="">
									<el-select popper-class="customCascader" v-model="item.sensorId" placeholder="请选择传感器" style="width: 100%;" @change="sensorIdChange(item.sensorId, index)">
										<el-option v-for="item in sensorIdOptions" :key="item.id" :label="item.id" :value="item.id">
										</el-option>
									</el-select>
								</el-form-item>
								<el-form-item label="采集项" prop="">
									<el-select popper-class="customCascader" v-model="item.dataPointId" placeholder="请选择采集项" style="width: 100%;">
										<el-option v-for="item in sensorTypeOptions" :key="item.id" :label="item.value" :value="item.id">
										</el-option>
									</el-select>
								</el-form-item>
							</template>
						</el-tab-pane>
					</el-tabs>
				</el-form-item>
			</div>
			
			<div class="form-flex">
				<el-form-item label="一般报警阈值" prop="threshold" v-if="ruleForm.isMultilevel || ruleForm.level === '1'">
					<el-input v-model.number="ruleForm.threshold" placeholder="请输入阈值" type="number" @input="ruleForm.threshold = validateNumber($event)" />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="严重报警阈值" prop="threshold2" v-if="ruleForm.isMultilevel || ruleForm.level === '2'">
					<el-input v-model.number="ruleForm.threshold2" placeholder="请输入阈值" type="number" @input="ruleForm.threshold2 = validateNumber($event)" />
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
		</el-form>
	</div>
</template>
<script>
import { validateSensorId, validateNumber } from '@/utils/validate'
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
			ruleForm: {
				alarmConId: '',
				name: '', // 报警名称
				level: '', // 报警级别
				alarmConfigurationDetailsList: [], // 采集项
				// isUp: '1',
				isEnabled: true,
				isMultilevel: true,
				noticeConfigurationId: '', // 报警通知策略
				type: '',
				threshold: '',
				threshold2: '',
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
				subPartId: [
					{
						required: true,
						message: '子部件id不能为空',
						trigger: 'change',
					},
				],
				threshold: [
					{
						required: true,
						message: '一般报警阈值不能为空',
						trigger: 'input',
					},
				],
				threshold2: [
					{
						required: true,
						message: '严重报警阈值不能为空',
						trigger: 'input',
					},
				],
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
			alarmConfigurationDetailsList: [
				{
					title: (this.lan=='zh'?'采集值':'Collected Value') + 1,
					threshold: '',
					threshold2: '',
					dataPointId: '',
					sensorId: '',
				}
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
			]
		}
	},
	props: {
		deviceAllList: {
			type: Array,
			default: () => [],
		},
		noticeAllList: {
			type: Array,
			default: () => [],
		},
		dialogVisible: {
			type: Boolean,
			default: false,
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
		type: {
			type: String,
			default: '',
		},
		sensorIdOptions: {
			type: Array,
			default: () => [],
		}
	},
	computed: {
    ...mapGetters([
      'lan'
    ])
  },
	mounted() {
		this.collectTab = (this.lan=='zh'?'采集值':'Collected Value') + 1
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
								type: res.data.type,
								name: res.data.name,
								subPartId: res.data.subPartId,
								subPartName: res.data.subPartName,
								description: res.data.description,
								isEnabled: res.data.isEnabled,
								isMultilevel: res.data.isMultilevel,
								noticeConfigurationId: res.data.noticeConfigurationId,
								threshold: res.data.threshold,
								threshold2: res.data.threshold2,
								alarmConId: res.data.alarmConId,
								level: res.data.level,
								alarmConfigurationDetailsList:
									res.data.alarmConfigurationDetailsList.map((item, index) => ({
										title: (this.lan=='zh'?'采集值':'Collected Value') + 1,
										threshold: item.threshold,
										threshold2: item.threshold2,
										sensorId: item.sensorId,
										dataPointId: item.dataPointId,
									})),
							}
							this.alarmConfigurationDetailsList =
								this.ruleForm.alarmConfigurationDetailsList
							if (this.ruleForm.alarmConfigurationDetailsList.length > 0) {
								this.ruleForm.threshold =
									this.ruleForm.alarmConfigurationDetailsList[0].threshold
								this.ruleForm.threshold2 =
									this.ruleForm.alarmConfigurationDetailsList[0].threshold2
							}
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

	methods: {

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

		submitForm(formEl = this.$refs.ruleFormRef) {
			if (!formEl) return
			return new Promise((resolve) => {
				formEl.validate((valid) => {
					if (valid) {
						this.ruleForm.alarmConfigurationDetailsList =
							this.alarmConfigurationDetailsList.map((item) => ({
								title: (this.lan=='zh'?'采集值':'Collected Value') + 1,
								threshold: this.ruleForm.threshold,
								threshold2: this.ruleForm.threshold2,
								sensorId: item.sensorId,
								dataPointId: item.dataPointId,
							}))
						this.ruleForm.alarmConId = this.formData.alarmConId
						this.ruleForm.type = this.type
						const obj = {
							oldData: this.oldData,
							ruleForm: this.ruleForm,
							formType: this.formType,
							alarmConId:
								this.formType === 'edit' ? this.formData.alarmConId : '',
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
				this.alarmConfigurationDetailsList = [
					{
						title: (this.lan=='zh'?'采集值':'Collected Value') + 1,
						threshold: '',
						threshold2: '',
						sensorId: '',
						dataPointId: '',
					}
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

