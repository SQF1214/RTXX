<template>
	<!-- 指导手册 -->
	<div class="Guidebook">
		<div class="sider" v-loading="listLoading">
			<div class="list-item" :class="[currentIndex===index ? 'isActive' : '', 'file' ]" v-for="(item,index) in fileList" :key="index" @click="changeFile(index)">
				{{item.name}}
				<span :class="getClass(item)">{{getName(item)}}</span>
			</div>
			<div v-if="!fileList.length" style="text-align: center;color: #9E9E9E;">暂无数据</div>
		</div>
		<div class="content" id="zoomable-area">
			<div class="toolbar" v-if="!error">
				<button @click="zoomOut">缩小</button>
				<span>{{ (scale * 100).toFixed(0) }}%</span>
				<button @click="zoomIn">放大</button>
				<button @click="resetZoom">重置</button>
			</div>
			<div class="pdf-viewer"
				v-loading="loading" 
				@wheel.stop
				@mousedown.stop="startDrag"
				@mousemove.stop="doDrag"
				@mouseup.stop="endDrag"
				@mouseleave.stop="endDrag"
     	  :style="containerTransform"
			>
				<div v-if="error" class="fallback">
						<p>当前信息无法加载，您可以<a :href="baseUrl +
						'/alarm/alarm/guidance/file/view/' +
						pdfUrl" target="_blank">点击查看</a></p>
				</div>
				<div class="pdf-container" v-else>
					<div v-for="(page, index) in pages" :key="index">
						<img :src="page" :alt="'pdf ' + (index + 1)" class="pdf-image">
					</div>
				</div>
			</div>
			<el-empty class="empty" v-if="!fileList.length" :image-size="200"></el-empty>
		</div>
	</div>
</template>

<script>
import { getguidanceFileList } from '@/api/config/dataConfig'
import { getToken, getTokenHead } from '@/utils/auth'
import { detailConfiguration } from '@/api/alert/alertConfig'
import { getSensorList } from '@/api/config/dataConfig'
import { getDictList } from '@/api/system'
import { mapGetters } from 'vuex'	
import axios from 'axios'
// ? 使用pdfjs-dist的2.7.570版本的es5产物,该版本的es5的build产物没有特殊写法,对本项目vue.config.js、babel.config.js的兼容性最好
import * as pdfjsLib from 'pdfjs-dist/es5/build/pdf'
import pdfWorker from 'pdfjs-dist/es5/build/pdf.worker.entry'
pdfjsLib.GlobalWorkerOptions.isEvalSupported = false // 关闭 eval 支持（防止漏洞）
// 配置 PDF.js worker 路径（关键！）
pdfjsLib.GlobalWorkerOptions.workerSrc = `//cdnjs.cloudflare.com/ajax/libs/pdf.js/${pdfjsLib.version}/pdf.worker.min.js`
export default {
	name: 'Guidebook',
	data() {
		return {

			pdfDoc: null, // PDF 文档对象
      numPages: 0, // 总页数
      scale: 1, // 初始缩放比例
      maxScale: 3, // 最大缩放比例
      minScale: 0.5, // 最小缩放比例
      // 拖拽相关状态
      isDragging: false,
      startX: 0,
      startY: 0,
      translateX: 0,
      translateY: 0,

			bg: require('@/assets/imgs/bg.png'),
			fileList: [],
			currentIndex: 0,
			pdfUrl: '',
			pages: [],
			listLoading: false,
			loading: false,
			error: false,
			alarmConfig: null,
			baseUrl: process.env.VUE_APP_BASE_API,
			guidetypeList: []
		}
	},

	mounted() {
		const queryData = JSON.parse(this.$route.query.data)
		this.alarmDetail = queryData.row
		this.getOption()

		const zoomableArea = document.getElementById('zoomable-area');
		let scale = 1; // 初始缩放比例
		
		zoomableArea.addEventListener('wheel', (event) => {
			event.preventDefault(); // 阻止默认的滚动行为
			const deltaY = event.deltaY; // 获取滚轮方向和速度
		
			// 计算新的缩放比例
			scale += deltaY * -0.01; // 每次滚轮滚动，缩放比例变化，这里乘以-0.01是为了调整速度
			scale = Math.min(Math.max(.125, scale), 4); // 限制缩放比例在0.125到4之间
		
			// 应用缩放变换
			zoomableArea.style.transform = `scale(${scale})`;
		});

	},

	computed: {
		...mapGetters(['lan']),
		containerTransform() {
      return {
        transform: `translate(${this.translateX}px, ${this.translateY}px) scale(${this.scale})`
      };
    }
	},

	methods: {

		 // 缩放方法
    zoomIn() {
      if (this.scale < this.maxScale) {
        this.scale += 0.1;
        this.reRenderAllPages();
      }
    },
    zoomOut() {
      if (this.scale > this.minScale) {
        this.scale -= 0.1;
        this.reRenderAllPages();
      }
    },
    resetZoom() {
      this.scale = 1; // 重置为初始缩放比例
      this.translateX = 0; // 同时重置位置
      this.translateY = 0;
      this.reRenderAllPages();
    },

		// 拖拽方法
    startDrag(event) {
      // 通常只响应左键拖拽
      if (event.button !== 0) return;
      this.isDragging = true;
      this.startX = event.clientX - this.translateX;
      this.startY = event.clientY - this.translateY;
      this.$refs.pdfContainer.style.cursor = 'grabbing'; // 改变光标样式
    },
    doDrag(event) {
      if (!this.isDragging) return;
      event.preventDefault(); // 防止文本选择等默认行为
      this.translateX = event.clientX - this.startX;
      this.translateY = event.clientY - this.startY;
    },
    endDrag() {
      this.isDragging = false;
      this.$refs.pdfContainer.style.cursor = 'grab';
    },


		getOption(){
			getDictList({
				type: 'guidebook_type',
				current: 1,
				size: -1,
			}).then((res) => {
				this.guidetypeList = res.data.records
				this.getAlarmConfig(this.alarmDetail.alarmConId)
			})
		},

		getName(item){
			const names = {
				'备件': {
					'en': 'Spare Part',
					'zh': '备件'
				},
				'SWI&OPL': {
					'en': 'SWI&OPL',
					'zh': 'SWI&OPL'
				},
				'Why-Why': {
					'en': 'Why-Why',
					'zh': 'Why-Why'
				}
			}
			const data = this.guidetypeList.find(i=>i.id==item.type)
			if(!data){
				return null
			}
			return names[data.name][this.lan]
		},

		getClass(item){
			const data = this.guidetypeList.find(i=>i.id==item.type)
			if(!data){
				return 'other'
			}
			if(data.value == '1'){
				return 'product'
			}else if(data.value == '3'){
				return 'yy'
			}else {
				return 'fault'
			}
		},

		// 获取报警配置
		getAlarmConfig(alarmConfigId) {
			this.listLoading = true
			detailConfiguration(alarmConfigId).then((res) => {
				this.alarmConfig = res.data
				this.getGuideBookList()
			}).catch(()=>{
				this.listLoading = false
			})
		},

		getGuideBookList(){
			if(this.alarmConfig?.alarmConfigurationDetailsList?.length>0){
				//获取传感器
				getSensorList({
					current: 1,
					pageSize: -1,
					search: this.alarmConfig.alarmConfigurationDetailsList[0].sensorId
				}).then(res=>{
					if(res?.data?.records?.length>0){
						getguidanceFileList({
							sensorType: res.data.records[0].sensorType
						}).then((res) => {
							if(res.data && res.data.length > 0){
								this.fileList = res.data.map((item) => {
									return {
										url: item.fileUrl,
										name: item.fileName,
										type: item.type
									}
								})
								this.listLoading = false
								// 默认加载第一条数据
								this.fileList[0].url && this.loadPdf(this.fileList[0].url)
							}
						})
					}
					this.listLoading = false
				}).catch(()=>{
					this.listLoading = false
				})
			}else{
				this.listLoading = false
			}
		},

		async loadPdf(url) {
			this.loading = true
			try {
				// 1. 直接请求本地 PDF 文件（注意路径！）
				const response = await axios.get(
					this.baseUrl + '/alarm/alarm/guidance/file/view/' +
						url,
					{
						responseType: 'arraybuffer', // 必须指定二进制类型
						headers: {
							Authorization: getTokenHead() + getToken() || '',
						},
					}
				)
				const loadingTask = pdfjsLib.getDocument({ data: response.data })
				const pdf = await loadingTask.promise
				const pageImages = []

				for (let pageNum = 1; pageNum <= pdf.numPages; pageNum++) {
					const page = await pdf.getPage(pageNum)
					const viewport = page.getViewport({ scale: 1 }) // scale 调大可提高清晰度

					const canvas = document.createElement('canvas')
					const context = canvas.getContext('2d')
					canvas.width = viewport.width
					canvas.height = viewport.height

					await page.render({ canvasContext: context, viewport }).promise
					pageImages.push(canvas.toDataURL())
					this.loading = false
				}

				this.pages = pageImages
				this.loading = false
			} catch (e) {
				console.error('PDF 加载失败:', e)
				this.error = true
				this.loading = false
			}
		},
		changeFile(index) {
			this.currentIndex = index
			this.pdfUrl = this.fileList[index].url
			this.loadPdf(this.pdfUrl)
		},
	},
}
</script>

<style lang="scss" scoped>
.Guidebook {
	width: 100%;
	height: calc(100vh - 120px);
	display: flex;
	.sider {
		height: 100%;
		flex-basis: 300px;
		background-color: #fff;
		border-right: 1px solid #ddd;
		box-shadow: 8px 0 15px -5px rgba(0, 0, 0, 0.2); /* 右侧阴影 */
		padding: 15px;

		.list-item{
			position: relative;
			span{
				position: absolute;
				bottom: 0px;
				right: 0;
				font-size: 12px;
				font-weight: bold;
				padding: 5px;
				border-radius: 5px 0 0 5px;
				pointer-events: none;
				&.product{
					background: #8DC63F;
					color: #FFFFFF;
				}
				&.fault{
					background: #DC362E;
					color: #FFFFFF;
				}
				&.yy{
					background: #004EA8;
					color: #FFFFFF;
				}
			}
		}
		
		.file {
			font-weight: 400;
			font-size: 14px;
			color: #35404f;
			display: flex;
			justify-content: center;
			padding: 10px 50px 10px 10px;
			line-height: 1.5;
			cursor: pointer;
			background-color: rgba(0, 78, 168, 0.1);
			margin-bottom: 10px;
		}
		.isActive {
			background-color: rgba(38, 68, 202, 0.83);
			color: #FFFFFF;
		}
	}
	.content {
		flex: 1;
		overflow-y: scroll;
		position: relative;
		.toolbar {
			position: absolute;
			top: 10px;
			left: 50%;
			transform: translateX(-50%);
			z-index: 100;
			background: rgba(255, 255, 255, 0.8);
			padding: 8px;
			border-radius: 4px;
			display: flex;
			gap: 10px;
		}
		.pdf-viewer {
			width: 100%;
			height:calc(100vh - 110px);
			position: relative;
			overflow: scroll;
			.pdf-container {
				width: 100%;
				position: absolute;
				top: 0;
				left: 0;
				cursor: grab; /* 提示可拖拽 */
				/* 拖拽的过渡效果可选，但有时会影响拖拽流畅度 */
				/* transition: transform 0.1s ease-out; */
			}
		}
		.pdf-image {
			width: 100%;
			display: block;
			object-fit: contain;
		}
		.fallback {
			text-align: center;
			color: #999;
			font-size: 14px;
			height: 100%;
			display: flex;
			justify-content: center;
			align-items: center;

			a {
				color: #007aff;
				text-decoration: underline;
			}
		}
		.empty {
			background-color: #fff;
			height: 100%;
		}
	}
}
</style>
