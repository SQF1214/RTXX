<!-- 新增/编辑指导文件 -->
<template>
	<div class="addForm">
		<el-form ref="ruleFormRef" :model="ruleForm" :rules="rules" label-width="auto" class="demo-ruleForm" status-icon>
			<div class="form-flex">
				<el-form-item label="指导文件类型" prop="type">
					<el-select v-model="ruleForm.type" placeholder="请选择指导文件类型">
						<el-option v-for="(item,index) in guidetypeList" :key="item.id" :label="item.name" :value="item.id" />
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="传感器类型" prop="sensorType">
					<el-select v-model="ruleForm.sensorType" placeholder="请选择传感器类型">
						<el-option v-for="(item,index) in sensorTypeOptions" :key="item.id" :label="lan=='en'?item.value:item.name" :value="item.id" />
					</el-select>
				</el-form-item>
			</div>
			<div class="form-flex">
				<el-form-item label="上传文件" prop="uploadFile">
					<el-upload class="upload-demo" accept=".pdf" :limit="1" drag :headers="uploadHeader" :action="baseUrl + '/alarm/alarm/guidance/file/upload'" :on-preview="handlePreview" :on-remove="handleRemove" :file-list="fileList" :on-success="handleSucess" :before-upload="beforeUpload" list-type="text">
						<i class="el-icon-upload"></i>
						<div class="el-upload__text">将文件拖到此处，或<em>点击上传</em>，支持.pdf文件</div>
					</el-upload>
				</el-form-item>
			</div>
		</el-form>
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
import { getToken } from '@/utils/auth'
import { getDictList } from '@/api/system'
import axios from 'axios'
import { mapGetters } from 'vuex'
import * as pdfjsLib from 'pdfjs-dist/es5/build/pdf'
import pdfWorker from 'pdfjs-dist/es5/build/pdf.worker.entry'

pdfjsLib.GlobalWorkerOptions.isEvalSupported = false // 关闭 eval 支持（防止漏洞）
// 配置 PDF.js worker 路径（关键！）
pdfjsLib.GlobalWorkerOptions.workerSrc = `//cdnjs.cloudflare.com/ajax/libs/pdf.js/${pdfjsLib.version}/pdf.worker.min.js`
export default {
	data() {
		return {
			guidetypeList: [],
			fileList: [],
			baseUrl: process.env.VUE_APP_BASE_API,
			uploadHeader: null,
			ruleForm: {
				type: '', // 指导文件类型
				fileName: '', // 文件名称
				sensorType: '', // 传感器类型
				uploadFile: {},
			},
			// 表单规则
			rules: {
				type: [
					{
						required: true,
						message: '指导文件类型不能为空',
						trigger: 'change',
					},
				],
				sensorType: [
					{
						required: true,
						message: '传感器不能为空',
						trigger: 'change',
					},
				],
				fileName: [
					{
						required: true,
						message: '文件名称不能为空',
						trigger: 'change',
					},
				],
				fileList: [
					// {
					// 	required: true,
					// 	message: '上传文件不能为空',
					// 	trigger: 'change',
					// },
					// { validator: validatePass, trigger: 'change' },
				],
				uploadFile: [
					{
						required: true,
						validator: (rule, value, callback) => {
							if (this.ruleForm[rule.field].url) {
								callback()
							} else {
								callback(new Error('请上传文件'))
							}
						},
						trigger: 'change',
					},
				],
			},
			name: null,
			previewDialogVisible: false,
			previewPdfPages: [],
			previewLoading: false,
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
					fileName: '', // 文件名称
					sensorType: '', // 传感器类型
				} // 重置
				setTimeout(() => {
					this.resetForm()
				})
				if (val && this.formType === 'edit') {
					this.fileList = [
						{
							name: this.formData.fileName,
							url: this.formData.fileUrl,
						},
					]
					this.ruleForm = {
						sensorType: this.formData.sensorType?Number(this.formData.sensorType):null,
						type: this.formData.type?Number(this.formData.type):null,
						fileName: this.formData.fileName,
						uploadFile: {
							name: this.formData.fileName,
							url: this.formData.fileUrl,
						}
					}
				}
			},
			deep: true,
			immediate: true,
		},
	},

	created() {
		this.getGuideType()
	},

	mounted() {
		this.uploadHeader = {
			Authorization: 'Bearer ' + getToken(),
		}
	},
	methods: {

		getGuideType(){
			getDictList({
				type: 'guidebook_type',
				current: 1,
				size: -1,
			}).then((res) => {
				this.guidetypeList = res.data.records
			})
		},

		beforeUpload(file) {
			const isPDF = file.type === 'application/pdf';
			if (!isPDF) {
				this.$message.error('只能上传 PDF 文件！');
				return false; // 阻止文件上传
			}
			return true; // 允许文件上传
		},

		submitForm(formEl = this.$refs.ruleFormRef) {
			if (!formEl) return
			return new Promise((resolve) => {
				formEl.validate((valid) => {
					if (valid) {
						const obj = {
							ruleForm: Object.assign({}, this.ruleForm, {
								fileName: this.ruleForm.uploadFile.name,
								fileUrl: this.ruleForm.uploadFile.url,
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

		async handlePreview(file) {
			let url = null
			if(file.url){
				url = file.url
				this.name = file.name
			}
			if(file?.response?.data?.newFilename){
				url = file.response.data.newFilename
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

		handleSucess(file, fileList) {
			this.ruleForm.uploadFile = {
				name: file.data.originalFilename,
				url: file.data.storagePath,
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