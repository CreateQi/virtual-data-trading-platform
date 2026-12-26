const target = process.env.VMQ_BACKEND || 'http://127.0.0.1:8081'
module.exports = {
  devServer: {
    port: 5502,
    historyApiFallback: { disableDotRule: true },
    proxy: {
      '/vmq-api': { target, pathRewrite: { '^/vmq-api': '' } },
      '/appHeart': { target },
      '/appPush': { target }
    }
  }
}
