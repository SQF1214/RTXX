module.exports = {
  presets: [
    ['@vue/app', {
      useBuiltIns: 'entry', // 启用入口文件 Polyfill
      corejs: 3, // 明确指定 core-js@3
      targets: {
        browsers: ['> 1%', 'last 2 versions']
      }
    }],
    ['@babel/preset-env']
  ]
}
