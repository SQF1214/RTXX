<template>
	<!-- 列表弹窗 -->
	<div :class="dialogTitle ? 'listDialog' : 'noTitleDialog'">
		<el-dialog :close-on-click-modal="false" :visible.sync="dialogVisible" :width="dialogWidth || '50%'" :before-close="handleClose" :modal-append-to-body="true">
			<template v-if="dialogTitle" slot="title">
				{{dialogTitle}}
			</template>
			<slot></slot>
			<span slot="footer" class="dialog-footer">
				<el-button @click="handleClose">取 消</el-button>
				<el-button :disabled="isOnlyRead" type="primary" :loading="loading" @click="dialogSubmit">确 定</el-button>
			</span>
		</el-dialog>
	</div>
</template>

<script>
export default {
	name: 'listDialog',

	components: {},

	data() {
		return {
			loading: false,
		}
	},

	props: {
		dialogVisible: {
			type: Boolean,
			default: false,
		},
		dialogType: {
			type: String,
			default: 'view',
		},
		dialogTitle: {
			type: String,
			default: '',
		},
		dialogWidth: {
			type: String,
			default: '',
		},
	},
	computed: {
		isOnlyRead() {
			return this.dialogType === 'view'
		},
	},
	mounted() {
		console.log('dialog mounted')
	},

	beforeDestroy() {
		console.log('dialog destroy')
	},

	methods: {
		// 关闭弹窗
		handleClose(done) {
			// this.$emit('resetForm')
			this.$emit('update:dialogVisible', false)
		},
		// 弹窗确认
		dialogSubmit() {
			this.$emit('dialogSubmit')
		},
	},
}
</script>

<style lang="scss" scoped>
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
