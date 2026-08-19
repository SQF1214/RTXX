<template>
  <div class="xiot-container">
    <el-card>
      <div class="filter-container">
        <div class="right-button">
          <el-button type="primary" @click="handleAdd">添加</el-button>
        </div>
      </div>
      <el-row>
        <el-col :span="24">
          <el-table
            v-loading="loading"
            :data="tableData"
          >
            <el-table-column prop="id" label="编号" />
            <el-table-column prop="audioName" label="音源名称" />
            <el-table-column prop="fileUrl" label="音源文件">
              <template slot-scope="scope">
                <el-button type="text" @click="handlePlay(scope.row)">点击播放</el-button>
              </template>
             </el-table-column>  
            <el-table-column prop="createTime" label="创建时间" />
            <el-table-column prop="isEnable" label="是否激活">
              <template slot-scope="scope">
                <el-button v-if="scope.row.isEnable==2" @click="active(scope.row)" type="text">立即激活</el-button>
                <span class="active" v-else>已激活</span>
              </template>
            </el-table-column>
            <el-table-column fixed="right" label="操作" width="150">
              <template slot-scope="scope">
                <el-button
                  type="text"
                  @click="deleteItem(scope.row)"
                >删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination
            background
            :current-page.sync="currentPage"
            layout="total, prev, pager, next"
            :total="total"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
          />
        </el-col>
      </el-row>
      <el-dialog
        :title="dialogType"
        :visible.sync="dialogVisible"
        width="600px"
      >
        <el-form
          ref="form"
          label-width="150px"
          :model="form"
          :rules="rules"
        >
          <el-form-item label="音源名称" prop="audioName">
					  <el-input v-model="form.audioName" placeholder="请输入音源名称" type="input" />
				  </el-form-item>
          <el-form-item label="音源文件" prop="fileUrl">
            <el-upload
              class="upload-demo"
              :headers="uploadHeader" 
              :action="baseUrl + '/alarm/alarm/alarmAudio/upload'"
              :before-upload="beforeUpload"
              :on-success="uploadSucess" 
              :file-list="fileList"
              :limit="1"
              list-type="text">
              <el-button size="small" type="primary">点击上传</el-button>
              <div slot="tip" class="el-upload__tip">只能上传mp3,wav,ogg文件，且不超过500kb</div>
            </el-upload>
          </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button
            v-repeatClick
            type="primary"
            @click="confirmDict('form')"
          >确 定</el-button>
        </span>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import axios from 'axios'
import { getAlertAudio, addAlertAudio, updateAlertAudio, delAlertAudio } from '@/api/config/alertAudio'
const defaultForm = {
  id: '',
  audioName: '',
  fileUrl: '',
  isEnable: '2'
}
import { getToken } from '@/utils/auth'
export default {
  data() {
    return {
      fileList: [],
      baseUrl: process.env.VUE_APP_BASE_API,
      uploadHeader: null,
      form: Object.assign({}, defaultForm),
      value: '',
      loading: false,
      dialogVisible: false,
      dialogType: '添加',
      tableData: [],
      multipleSelection: [],
      rules: {
        audioName: [{ required: true, message: '请输入音源名称', trigger: 'change' }],
        fileUrl: [{ required: true, message: '请上传音频文件', trigger: 'change' }]
      },
      dictType: [],
      currentPage: 1,
      pageSize: 10,
      total: 0
    }
  },
  mounted() {
    this.initAll()
    this.uploadHeader = {
			Authorization: 'Bearer ' + getToken(),
		}
  },
  methods: {

    async active(row){
      row.isEnable = 1
      await updateAlertAudio(row)
      this.$message({
        type: 'success',
        message: '激活成功'
      })
      this.getAudioList()
    },

    handlePlay(row){
      axios.get(
        this.baseUrl + '/alarm/alarm/alarmAudio/view/' + row.id,
        {
          headers: {
            Authorization: `Bearer ${getToken()}`, // 携带 Token
          },
          responseType: 'blob', // 接收二进制数据
        }
      ).then(response => {
        	const blob = new Blob([response.data])
          this.audio = new Audio(URL.createObjectURL(blob))
          this.audio.play()
      })
    },

    beforeUpload(file) {
      const fileExtension = file.name.split('.').pop().toLowerCase();
      const allowedExtensions = ['wav', 'mp3', 'ogg'];
      
      if (allowedExtensions.includes(fileExtension)) {
        return true; 
      } else {
        message.error('Only WAV, MP3, and ODD files are allowed.');
        return false; 
      }
		},

    async uploadSucess(file, fileList) {
      this.form.fileUrl = file.data.storagePath
      this.form.audioFilename = file.data.audioFilename
		},

    handleSizeChange(val) {
      this.pageSize = val
      this.getAudioList()
    },
    handleCurrentChange(val) {
      this.currentPage = val
      this.getAudioList()
    },
    initAll() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      Promise.all([getAlertAudio(datas)])
        .then(([one, two]) => {
          this.loading = false
          // 获取字典列表
          this.tableData = one.data.records
          this.total = one.data.total
        })
        .catch(err => {
          console.log(err)
        })
    },

    getAudioList() {
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      getAlertAudio(datas)
        .then(res => {
          this.loading = false
          this.tableData = res.data.records
          this.total = res.data.total
        })
        .catch(err => {
          console.log(err)
        })
    },
    handleAdd() {
      if (this.$refs['form'] !== undefined) {
        this.$refs['form'].resetFields()
      }
      this.form = Object.assign({}, defaultForm)
      this.fileList = []
      this.dialogType = '添加'
      this.dialogVisible = true
    },

    confirmDict(formName) {
      const userId = this.$store.state.user.userId
      this.$refs[formName].validate(async valid => {
        if (valid) {
          this.form.userId = userId
          await addAlertAudio(this.form)
          this.dialogVisible = false
          this.$message({
            type: 'success',
            message: `${this.dialogType}成功`
          })
          this.getAudioList()
        } else {
          return false
        }
      })
    },
    // 删除单条
    deleteItem(row) {
      this.$confirm('是否删除该条数据？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => { 
        delAlertAudio(row.id).then(res=>{
          this.$message({
            type: 'success',
            message: `删除成功`
          })
          this.getAudioList()
        })
      })
    },
  }
}
</script>
<style scoped>
.active{
  color: rgb(13, 156, 13);
  font-size: 13px;
  font-weight: 800;
}
</style>
