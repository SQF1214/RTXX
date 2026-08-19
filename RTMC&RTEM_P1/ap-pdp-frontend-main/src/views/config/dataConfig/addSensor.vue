<!-- 新增/编辑传感器 -->
<template>
	<div class="addForm">
		<el-form ref="ruleFormRef" :model="ruleForm" :rules="rules" label-width="auto" class="demo-ruleForm" status-icon>
			<div class="form-flex">
				<el-form-item label="所属域" prop="belong">
					<el-select v-model="ruleForm.belong" placeholder="请选择所属域">
						<el-option v-for="item in belongList" :key="item.value" :label="item.label" :value="item.value">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="传感器id" prop="sensorId">
					<el-input v-model="ruleForm.sensorId" placeholder="例：P-E-3-PH-1" />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="传感器名称" prop="sensorName">
					<el-input v-model="ruleForm.sensorName" placeholder="请输入传感器名称" clearable />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="传感器类型" prop="sensorType">
					<el-select popper-class="customCascader" v-model="ruleForm.sensorType" placeholder="请选择传感器类型">
						<el-option v-for="item in sensorTypeOptions" :key="item.id" :label="lan=='en'?item.value:item.name" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="子部件id" prop="subPartId">
					<el-cascader popper-class="customCascader" v-model="ruleForm.subPartId" :options="deviceAllList" :show-all-levels="false" placeholder="请选择子部件id"></el-cascader>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="上传图片" prop="uploadFile">
					<el-upload class="avatar-uploader" :headers="uploadHeader" :show-file-list="false" :limit="1" :action="baseUrl + '/alarm/alarm/guidance/file/upload'" :on-remove="handleRemove" :on-success="handleSucess" list-type="picture-card">
						<img v-if="pic" :src="imageUrl" class="avatar" alt="logo" />
						<i v-else class="el-icon-plus avatar-uploader-icon"></i>
					</el-upload>
				</el-form-item>
			</div>
		</el-form>
	</div>
</template>
<script>
import { getToken } from '@/utils/auth'
import axios from 'axios'
import { validateSensorId, validateNumber } from '@/utils/validate'
import { mapGetters } from 'vuex'
export default {
	data() {
		return {
			belongList: [{
				value: 'rtmc',
				label: 'RTMC'
			},{
				value: 'rtem',
				label: 'RTEM'
			}],
			imageUrl: null,
			pic: '',
			baseUrl: process.env.VUE_APP_BASE_API,
			uploadHeader: null,
			ruleForm: {
				belong: '',
				sensorName: '', // 传感器名称
				sensorType: '', // 传感器类型
				sapFunctionalLocation: '', // SAP设备功能位置
				sensorId: '', // 传感器id
				subPartId: '', // 子部件id
			},
			// 表单规则
			rules: {
				belong: [
					{
						required: true,
						message: '所属域不能为空',
						trigger: 'change',
					},
				],
				sensorId: [
					{
						required: true,
						message: '传感器id不能为空',
						trigger: 'change',
					},
					{ validator: validateSensorId, trigger: ['change'] },
				],
				sensorName: [
					{
						required: true,
						message: '传感器名称不能为空',
						trigger: 'change',
					},
				],
				sensorType: [
					{
						required: true,
						message: '传感器类型不能为空',
						trigger: 'change',
					},
				],
				subPartId: [
					{
						required: true,
						message: '子部件id不能为空',
						trigger: 'change',
					},
				]
			},
		}
	},
	props: {
		sensorTypeOptions: {
			type: Array,
			default: () => [],
		},
		deviceAllList: {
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
					belong: '',
					sensorName: '', // 传感器名称
					sensorType: '', // 传感器类型
					sapFunctionalLocation: '', // SAP设备功能位置
					sensorId: '', // 传感器id
					subPartId: '', // 子部件id
				} // 重置
				this.resetForm()
				if (val && this.formType === 'edit') {
					this.pic = this.formData.pictureUrl
          if(this.pic){
            this.loadImage()
          }
					this.ruleForm = {
						sensorId: this.formData.sensorId,
						belong: this.formData.belong,
						sensorName: this.formData.sensorName,
						sapFunctionalLocation: this.formData.sapFunctionalLocation,
						sensorType: Number(this.formData.sensorType),
						subPartId: [
							this.formData.sapFunctionalLocation,
							this.formData.subPartId,
						],
					}
				}
			},
			deep: true,
			immediate: true,
		},
	},
	
	mounted() {
		this.uploadHeader = {
			Authorization: 'Bearer ' + getToken(),
		}
	},

	methods: {

		async loadImage() {
      try {
        const response = await axios.get(this.baseUrl + '/alarm/alarm/guidance/file/view/' + this.pic, {
          headers: {
            Authorization: `Bearer ${getToken()}`, // 携带 Token
          },
          responseType: 'blob', // 接收二进制数据
        });

        const blob = new Blob([response.data]);
        this.imageUrl = URL.createObjectURL(blob); // 生成临时 URL
      } catch (error) {
        console.error('图片加载失败', error);
      }
    },

		submitForm(formEl = this.$refs.ruleFormRef) {
			if (!formEl) return
			return new Promise((resolve) => {
				formEl.validate((valid) => {
					if (valid) {
						const obj = {
							ruleForm: Object.assign({}, this.ruleForm, {
								sapFunctionalLocation: this.ruleForm.subPartId[0],
								subPartId: this.ruleForm.subPartId[1],
							}),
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

		handleRemove(file, fileList) {
			this.fileList = []
		},
		handleSucess(res, file) {
			this.ruleForm.pictureUrl = res.data.storagePath
			this.pic = res.data.storagePath
      this.loadImage()
		},
	},

	beforeUnmount() {
    if (this.imageUrl) URL.revokeObjectURL(this.imageUrl); // 组件销毁时释放内存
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
.avatar-uploader .el-upload {
	border: 1px dashed #d9d9d9;
	border-radius: 6px;
	cursor: pointer;
	position: relative;
	overflow: hidden;
}
.avatar-uploader .el-upload:hover {
	border-color: #409eff;
}
.myPic {
	width: 100px;
	height: 100px;
}
/deep/ .el-upload {
	img {
		width: 148px;
		height: 148px;
		display: block;
	}
}
</style>