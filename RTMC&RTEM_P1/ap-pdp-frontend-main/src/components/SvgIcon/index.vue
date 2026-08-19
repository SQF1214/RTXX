<template>
	<div v-if="isExternal" :style="styleExternalIcon" v-on="$listeners" class="svg-external-icon svg-icon" />
	<svg v-else :class="svgClass" v-on="$listeners" aria-hidden="true">
		<use :href="iconName" />
	</svg>
</template>

<script>
// doc: https://panjiachen.github.io/vue-element-admin-site/feature/component/svg-icon.html#usage
import { isExternal } from '@/utils/validate'

export default {
	name: 'SvgIcon',
	props: {
		iconClass: {
			type: String,
			required: true,
		},
		className: {
			type: String,
			default: '',
		},
	},
	computed: {
		isExternal() {
			return isExternal(this.iconClass)
		},
		iconName() {
			return `#icon-${this.iconClass}`
		},
		svgClass() {
			if (this.className) {
				return 'svg-icon ' + this.className
			} else {
				return 'svg-icon'
			}
		},
		styleExternalIcon() {
			return {
				mask: `url(${this.iconClass}) no-repeat 50% 50%`,
				'-webkit-mask': `url(${this.iconClass}) no-repeat 50% 50%`,
			}
		},
	},
}
</script>

<style scoped>
.svg-icon {
	width: 1.1em;
	height: 1.1em;
	vertical-align: middle;
	fill: rgba(0, 78, 168, 1);
	overflow: hidden;
}

.svg-external-icon {
	background-color: currentColor;
	mask-size: cover !important;
	display: inline-block;
}
</style>
