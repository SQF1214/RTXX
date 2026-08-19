<template>
	<!-- 导入弹窗 -->
	<el-dialog :close-on-click-modal="clickfalse" :title="orderImport.title" :visible.sync="orderImport.orderImportDialog" width="400px" :modal-append-to-body="true" :append-to-body='true'>
		<el-form ref="form">
			<el-form-item>
				<el-upload class="upload-demo" accept=".csv" drag :action="baseUrl + url" :on-success="handleImportantSuccess" :headers="uploadHeader" :file-list="orderImport.fileList">
					<i class="el-icon-upload"></i>
					<div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
					<div class="el-upload__tip" slot="tip">提示：仅允许导入csv格式文件！</div>
				</el-upload>
			</el-form-item>
		</el-form>
		<div slot="footer" class="dialog-footer">
			<el-button @click="handleCancel">取 消</el-button>
		</div>
	</el-dialog>
</template>

<script>
import { getToken } from '@/utils/auth'
export default {
	name: 'importDialog',

	components: {},

	data() {
		return {
			baseUrl: null,
			uploadHeader: null,
			clickfalse:false
		}
	},

	props: {
		orderImport: {
			type: Object,
			default: () => ({}),
		},
		url: {
			type: String,
			default: '',
		},
	},

	mounted() {
		this.baseUrl = process.env.VUE_APP_BASE_API
		this.uploadHeader = {
			Authorization: 'Bearer ' + getToken(),
		}
	},

	methods: {
		handleCancel() {
			this.orderImport.orderImportDialog = false
		},
		handleImportantSuccess(res) {
			this.$emit('handleImportantSuccess', res)
		},
	},
}
</script>