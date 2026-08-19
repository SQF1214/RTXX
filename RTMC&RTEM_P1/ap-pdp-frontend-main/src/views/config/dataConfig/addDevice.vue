<!-- 新增/编辑设备 -->
<template>
	<div class="addForm">
		<el-form ref="ruleFormRef" :model="ruleForm" :rules="rules" label-width="auto" class="demo-ruleForm" status-icon>
			<div class="form-flex">
				<el-form-item label="SAP设备功能位置" prop="sapFunctionalLocation">
					<el-input v-model="ruleForm.sapFunctionalLocation" placeholder="例:A7V0-MEC-MIX-MIXER04-MIXINGAR" />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="子部件id" prop="subPartId">
					<el-input v-model="ruleForm.subPartId" placeholder="例：10000000000000525" clearable />
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="子部件名称" prop="subPartName">
					<el-input v-model="ruleForm.subPartName" placeholder="请输入子部件名称"></el-input>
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
export default {
	data() {
		return {
      imageUrl: null,
			baseUrl: process.env.VUE_APP_BASE_API,
			uploadHeader: null,
			pic: '',
			ruleForm: {
				subPartId: '', // 子部件id
				subPartName: '', // 子部件名称
				// plant: '', // 工厂
				sapFunctionalLocation: '', // SAP设备功能位置
				pictureUrl: '', // 上传图片
			},
			// 表单规则
			rules: {
				sapFunctionalLocation: [
					{
						required: true,
						message: 'SAP设备功能位置不能为空',
						trigger: 'change',
					},
				],
				subPartId: [
					{
						required: true,
						message: '子部件id不能为空',
						trigger: 'change',
					},
					// { validator: validateNumber, trigger: ['change'] },
				],
				subPartName: [
					{
						required: true,
						message: '子部件名称不能为空',
						trigger: 'change',
					},
				],
				plant: [
					{
						required: true,
						message: '工厂不能为空',
						trigger: 'change',
					},
				],
				mu: [
					{
						required: true,
						message: '生产单元不能为空',
						trigger: 'change',
					},
				],
				area: [
					{
						required: true,
						message: '区域不能为空',
						trigger: 'change',
					},
				],
				equipmentName: [
					{
						required: true,
						message: '设备名称不能为空',
						trigger: 'change',
					},
				],
				equipmentPartName: [
					{
						required: true,
						message: '部件名称不能为空',
						trigger: 'change',
					},
				],
			},
		}
	},
	props: {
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
	watch: {
		dialogVisible: {
			handler(val) {
				this.ruleForm = {
					subPartId: '', // 子部件id
					subPartName: '', // 子部件名称
					sapFunctionalLocation: '', // SAP设备功能位置
				} // 重置
				// setTimeout(() => {
				this.resetForm()
				// })
				if (val && this.formType === 'edit') {
					this.pic = this.formData.pictureUrl
          if(this.pic){
            this.loadImage()
          }
					this.ruleForm = {
						subPartId: this.formData.subPartId,
						subPartName: this.formData.subPartName,
						sapFunctionalLocation: this.formData.sapFunctionalLocation,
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

  beforeUnmount() {
    if (this.imageUrl) URL.revokeObjectURL(this.imageUrl); // 组件销毁时释放内存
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
				// this.$refs.ruleFormRef.clearValidate()
				this.ruleForm.pictureUrl = ''
				this.pic = ''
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
