export default defineAppConfig({
  pages: [
    'pages/index/index',
    'pages/account-edit/index',
    'pages/account-detail/index',
    'pages/mine/index'
  ],
  window: {
    backgroundTextStyle: 'light',
    navigationBarBackgroundColor: '#4F6EF7',
    navigationBarTextStyle: 'white',
    navigationBarTitleText: '资产管家',
    backgroundColor: '#F5F6FA'
  },
  tabBar: {
    color: '#9AA0AE',
    selectedColor: '#4F6EF7',
    backgroundColor: '#FFFFFF',
    borderStyle: 'white',
    list: [
      { pagePath: 'pages/index/index', text: '总览' },
      { pagePath: 'pages/mine/index', text: '我的' }
    ]
  }
})
