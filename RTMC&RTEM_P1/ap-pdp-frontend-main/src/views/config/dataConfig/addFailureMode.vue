<!-- 新增/编辑失效模式 -->
<template>
	<div class="addForm">
		<el-form ref="ruleFormRef" :model="ruleForm" :rules="rules" label-width="auto" class="demo-ruleForm" status-icon>
			<div class="form-flex">
				<el-form-item label="传感器类型" prop="sensorType">
					<el-select v-model="ruleForm.sensorType" placeholder="请选择传感器类型">
						<el-option v-for="(item,index) in sensorTypeOptions" :key="item.id" :label="lan=='en'?item.value:item.name" :value="item.id" />
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="现象" prop="failureModeName">
					<el-input v-model="ruleForm.failureModeName" placeholder="请输入现象" clearable />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="失效模式" prop="failureModeDescription">
					<el-input type="textarea" :autosize="{ minRows: 2, maxRows: 4}" v-model="ruleForm.failureModeDescription" placeholder="请输入失效模式"></el-input>
				</el-form-item>
			</div>

			<div class="form-flex">
				<el-form-item label="维修方式" prop="repairMethod">
					<el-input type="textarea" :autosize="{ minRows: 2, maxRows: 4}" v-model.number="ruleForm.repairMethod" placeholder="请输入维修方式" />
				</el-form-item>
			</div>

		</el-form>
	</div>
</template>
<script>
import { getDictList } from '@/api/system'
import { mapGetters } from 'vuex'
export default {
	data() {
		return {
			ruleForm: {
				failureModeName: '', // 失效模式名称
				failureModeDescription: '', // 故障现象
				sensorType: '', // 传感器类型
				repairMethod: '', // 维修方式
			},
			// 表单规则
			rules: {
				sensorType: [
					{
						required: true,
						message: '传感器类型不能为空',
						trigger: 'change',
					},
				],
				failureModeName: [
					{
						required: true,
						message: '失效模式名称不能为空',
						trigger: 'change',
					},
				],
				failureModeDescription: [
					{
						required: true,
						message: '故障现象不能为空',
						trigger: 'change',
					},
				],
				repairMethod: [
					{
						required: true,
						message: '维修方式不能为空',
						trigger: 'change',
					},
				],
			},
			sensorList: []
		}
	},
	props: {
		sensorTypeOptions: {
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
					failureModeName: '', // 失效模式名称
					failureModeDescription: '', // 故障现象
					sensorType: '', //   传感器类型
					repairMethod: '', // 维修方式
				} // 重置
				setTimeout(() => {
					this.resetForm()
				})
				if (val && this.formType === 'edit') {
					this.ruleForm = {
						sensorType: Number(this.formData.sensorType),
						failureModeName: this.formData.failureModeName,
						failureModeDescription: this.formData.failureModeDescription,
						repairMethod: this.formData.repairMethod,
					}
				}
			},
			deep: true,
			immediate: true,
		},
	},

	methods: {

		submitForm(formEl = this.$refs.ruleFormRef) {
			if (!formEl) return
			return new Promise((resolve) => {
				formEl.validate((valid) => {
					if (valid) {
						const obj = {
							ruleForm: Object.assign({}, this.ruleForm),
							formType: this.formType,
							failureModeId:
								this.formType === 'edit' ? this.formData.failureModeId : '',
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
				this.$refs.ruleFormRef.clearValidate()
			}
		},
	},
}
</script>
<style lang="scss">
.customCascader {
	z-index: 2096 !important;
}
</style>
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