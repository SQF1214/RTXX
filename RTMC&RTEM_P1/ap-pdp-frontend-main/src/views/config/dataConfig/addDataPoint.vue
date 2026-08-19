<!-- 新增/编辑采集点 -->
<template>
	<div class="addForm">
		<el-form ref="ruleFormRef" :model="ruleForm" :rules="rules" label-width="auto" class="demo-ruleForm" status-icon>
			<div class="form-flex">
				<el-form-item label="采集点id" prop="dataPointId">
					<el-input v-model="ruleForm.dataPointId" placeholder="例：P-E-3-PH-1" />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="采集点类型" prop="dataPointType">
					<!-- <el-input v-model="ruleForm.dataPointType" placeholder="请输入采集点类型" clearable /> -->
					<el-select popper-class="customCascader" v-model="ruleForm.dataPointType" placeholder="请选择采集点类型">
						<el-option v-for="(item,index) in dataPointTypeOptins" :key="item.id + index" :label="lan=='en'?item.value:item.name" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="传感器id" prop="sensorId">
					<!-- <el-input v-model="ruleForm.sensorId" placeholder="请输入传感器id"></el-input> -->
					<el-select popper-class="customCascader" v-model="ruleForm.sensorId" placeholder="请选择传感器id">
						<el-option v-for="(item,index) in sensorIdOptions" :key="item.id + index" :label="item.value" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
			</div>

			<div class="form-flex">
				<el-form-item label="数据类型" prop="dataType">
					<!-- <el-input v-model="ruleForm.dataType" placeholder="请输入数据类型" /> -->
					<el-select popper-class="customCascader" v-model="ruleForm.dataType" placeholder="请选择数据类型">
						<el-option v-for="(item,index) in dataTypeOptins" :key="item.id + index" :label="item.value" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="单位" prop="unit">
					<el-input v-model="ruleForm.unit" placeholder="例：PH" />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="备注" prop="remark">
					<el-input v-model="ruleForm.remark" placeholder="请输入备注" type="textarea" :autosize="{ minRows: 3, maxRows: 3 }" />
				</el-form-item>
			</div>
		</el-form>
	</div>
</template>
<script>
import { mapGetters } from 'vuex'	
export default {
	data() {
		return {
			ruleForm: {
				dataPointType: '', // 采集点类型
				sensorId: '', // 传感器id
				dataType: '', // 数据类型
				dataPointId: '', // 采集点id
				unit: '', // 单位
				remark: '',
			},
			// 表单规则
			rules: {
				dataPointId: [
					{
						required: true,
						message: '采集点id不能为空',
						trigger: 'change',
					},
				],
				dataPointType: [
					{
						required: true,
						message: '采集点类型不能为空',
						trigger: 'change',
					},
				],
				sensorId: [
					{
						required: true,
						message: '传感器id不能为空',
						trigger: 'change',
					},
				],
				dataType: [
					{
						required: true,
						message: '数据类型不能为空',
						trigger: 'change',
					},
				],
				unit: [
					{
						required: true,
						message: '单位不能为空',
						trigger: 'change',
					},
				]
			},
		}
	},
	props: {
		sensorIdOptions: {
			type: Array,
			default: () => [],
		},
		dataTypeOptins: {
			type: Array,
			default: () => [],
		},
		dataPointTypeOptins: {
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
	},
	computed: {
		...mapGetters(['lan']),
	},
	watch: {
		dialogVisible: {
			handler(val) {
				this.ruleForm = {
					dataPointType: '', // 采集点类型
					sensorId: '', // 传感器id
					dataType: '', // 数据类型
					dataPointId: '', // 采集点id
					unit: '', // 单位
					remark: '',
				} // 重置
				setTimeout(() => {
					this.resetForm()
				})
				if (val && this.formType === 'edit') {
					this.ruleForm = {
						dataPointId: this.formData.dataPointId,
						dataPointType: Number(this.formData.dataPointType),
						sensorId: this.formData.sensorId,
						dataType: Number(this.formData.dataType),
						unit: this.formData.unit,
						remark: this.formData.remark,
					}
				}
			},
			deep: true,
			immediate: true,
		},
	},
	mounted() {
		console.log('datapoint')
	},
	methods: {
		submitForm(formEl = this.$refs.ruleFormRef) {
			if (!formEl) return
			return new Promise((resolve) => {
				formEl.validate((valid) => {
					if (valid) {
						const obj = {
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
	.el-cascader {
		width: 100%;
	}
	.el-select {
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
</style>