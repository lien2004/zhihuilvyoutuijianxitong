<template>
  <div>
    <!-- 汇总卡片 -->
    <el-row :gutter="14">
      <el-col v-for="card in cards" :key="card.label" :xs="12" :sm="8" :md="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-icon" :style="{ background: card.color }">
            <el-icon :size="20"><component :is="card.icon" /></el-icon>
          </div>
          <div>
            <div class="stat-value">{{ card.value }}</div>
            <div class="stat-label">{{ card.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 用户增长 / 推荐次数 / 系统访问量 -->
    <el-row :gutter="14" style="margin-top: 14px">
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><b>👥 用户增长统计</b> <span class="card-sub">近 30 日新增 / 累计</span></template>
          <div ref="growthRef" class="chart" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><b>🤖 推荐次数统计</b> <span class="card-sub">近 30 日推荐 / 累计</span></template>
          <div ref="recTrendRef" class="chart" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><b>📊 系统访问量统计</b> <span class="card-sub">近 30 日 · 按对象类型</span></template>
          <div ref="visitRef" class="chart" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区 -->
    <el-row :gutter="14" style="margin-top: 14px">
      <el-col :xs="24" :lg="14">
        <el-card shadow="never">
          <template #header><b>🔥 热门景点 TOP8（浏览量）</b></template>
          <div ref="hotRef" class="chart" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="10">
        <el-card shadow="never">
          <template #header><b>🗺️ 目的地景点分布 TOP10</b> <span class="card-sub">按收录景点数量</span></template>
          <div ref="destRef" class="chart" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="14" style="margin-top: 14px">
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><b>🎯 用户偏好雷达（分类交互量）</b></template>
          <div ref="radarRef" class="chart" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><b>🍰 景点分类占比</b></template>
          <div ref="catRef" class="chart" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><b>🤖 智能服务效果</b></template>
          <div class="effect">
            <div class="effect-item">
              <div class="effect-num" style="color:#409eff">{{ effect.clickRate }}%</div>
              <div class="effect-label">推荐点击率</div>
              <div class="effect-sub">共推荐 {{ effect.total }} 次 / 点击 {{ effect.clicked }} 次</div>
            </div>
            <el-divider />
            <div class="effect-item">
              <div class="effect-num" style="color:#e6a23c">{{ effect.agentTasks }}</div>
              <div class="effect-label">Agent 任务数</div>
              <div class="effect-sub">平均耗时 {{ effect.agentAvgDuration }} 秒</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row style="margin-top: 14px">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header><b>📈 近 7 天运营趋势（订单量 / 用户行为量）</b></template>
          <div ref="trendRef" class="chart-wide" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, nextTick } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/request'

const loading = ref(true)
const data = ref({})

const effect = computed(() => data.value.recommendEffect || {})

const cards = computed(() => {
  const s = data.value.summary || {}
  return [
    { label: '注册用户', value: s.userCount ?? '-', icon: 'User', color: '#409eff' },
    { label: '今日新增用户', value: s.todayNewUsers ?? '-', icon: 'Plus', color: '#67c23a' },
    { label: '在售景点', value: s.attractionCount ?? '-', icon: 'Place', color: '#00b2a9' },
    { label: '订单总数', value: s.orderCount ?? '-', icon: 'Tickets', color: '#e6a23c' },
    { label: '营收(元)', value: s.revenue ?? '-', icon: 'Wallet', color: '#f56c6c' },
    { label: '酒店预订', value: s.bookingCount ?? '-', icon: 'OfficeBuilding', color: '#9a6fe0' },
    { label: '推荐总数', value: s.recommendTotal ?? '-', icon: 'MagicStick', color: '#ff7ca8' },
    { label: '今日访问量', value: s.todayVisits ?? '-', icon: 'View', color: '#5ad8a6' },
  ]
})

// echarts 实例集中管理，页面销毁时释放
const instances = []
const growthRef = ref()
const recTrendRef = ref()
const visitRef = ref()
const hotRef = ref()
const destRef = ref()
const radarRef = ref()
const catRef = ref()
const trendRef = ref()

const render = (el, option) => {
  if (!el) return
  const chart = echarts.init(el)
  chart.setOption(option)
  instances.push(chart)
}

const renderAll = () => {
  const d = data.value

  // ---- 用户增长统计（柱状新增 + 折线累计，双 Y 轴） ----
  const g = d.userGrowth || { days: [], newUsers: [], totalUsers: [] }
  render(growthRef.value, {
    tooltip: { trigger: 'axis' },
    legend: { data: ['每日新增', '累计用户'], top: 0 },
    grid: { left: 8, right: 8, top: 36, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: g.days, boundaryGap: false,
             axisLabel: { interval: 6 } },
    yAxis: [
      { type: 'value', name: '新增', minInterval: 1 },
      { type: 'value', name: '累计', minInterval: 1, splitLine: { show: false } },
    ],
    series: [
      { name: '每日新增', type: 'bar', data: g.newUsers, barWidth: '45%',
        itemStyle: { color: '#409eff', borderRadius: [3, 3, 0, 0] } },
      { name: '累计用户', type: 'line', yAxisIndex: 1, data: g.totalUsers, smooth: true,
        symbolSize: 4, itemStyle: { color: '#67c23a' },
        lineStyle: { width: 2, color: '#67c23a' } },
    ],
  })

  // ---- 推荐次数统计（柱状每日 + 折线累计，双 Y 轴） ----
  const rt = d.recommendTrend || { days: [], daily: [], total: [] }
  const algoMap = { CF: '协同过滤', CB: '内容推荐', Hybrid: '混合推荐', Agent: 'Agent' }
  const algoText = Object.entries(rt.algorithmDist || {})
    .map(([k, v]) => `${algoMap[k] || k} ${v} 次`).join(' / ')
  render(recTrendRef.value, {
    tooltip: { trigger: 'axis' },
    legend: { data: ['每日推荐', '累计推荐'], top: 0 },
    grid: { left: 8, right: 8, top: 36, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: rt.days, boundaryGap: false,
             axisLabel: { interval: 6 } },
    yAxis: [
      { type: 'value', name: '次数', minInterval: 1 },
      { type: 'value', name: '累计', minInterval: 1, splitLine: { show: false } },
    ],
    series: [
      { name: '每日推荐', type: 'bar', data: rt.daily, barWidth: '45%',
        itemStyle: { color: '#9a6fe0', borderRadius: [3, 3, 0, 0] } },
      { name: '累计推荐', type: 'line', yAxisIndex: 1, data: rt.total, smooth: true,
        symbolSize: 4, itemStyle: { color: '#ff7ca8' },
        lineStyle: { width: 2, color: '#ff7ca8' } },
    ],
    graphic: algoText ? [{
      type: 'text', left: 'center', bottom: 0,
      style: { text: `算法构成：${algoText}`, fontSize: 11, fill: '#909399' },
    }] : [],
  })

  // ---- 系统访问量统计（按对象类型堆叠面积） ----
  const vt = d.visitTrend || { days: [], series: {} }
  const typeName = { attraction: '景点', hotel: '酒店', restaurant: '餐厅', route: '路线' }
  const typeColor = { attraction: '#409eff', hotel: '#9a6fe0', restaurant: '#e6a23c', route: '#67c23a' }
  render(visitRef.value, {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, data: Object.keys(vt.series).map((k) => typeName[k] || k) },
    grid: { left: 8, right: 8, top: 36, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: vt.days, boundaryGap: false,
             axisLabel: { interval: 6 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: Object.entries(vt.series).map(([type, values]) => ({
      name: typeName[type] || type, type: 'line', stack: 'visits', data: values,
      smooth: true, symbol: 'none',
      itemStyle: { color: typeColor[type] || '#909399' },
      areaStyle: { opacity: 0.25 },
      emphasis: { focus: 'series' },
    })),
  })

  render(hotRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 8, right: 24, top: 10, bottom: 10, containLabel: true },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: (d.hotAttractions || []).map((i) => i.name).reverse(),
             axisLabel: { width: 90, overflow: 'truncate' } },
    series: [{ type: 'bar', data: (d.hotAttractions || []).map((i) => i.viewCount).reverse(),
               barWidth: 14, itemStyle: { color: '#409eff', borderRadius: [0, 6, 6, 0] },
               label: { show: true, position: 'right' } }],
  })

  // ---- 目的地景点分布（TOP10 + 其他，横向条形；"其他"置底） ----
  const dests = d.destinationDist || []
  const otherRow = dests.find((i) => i.name === '其他城市')
  const ranked = dests.filter((i) => i.name !== '其他城市').reverse()
  const ordered = otherRow ? [...ranked, otherRow] : ranked
  render(destRef.value, {
    tooltip: { trigger: 'axis', axisPointer: { type: 'none' },
               formatter: (ps) => {
                 const p = ps[0]
                 return `${p.name}：${p.value} 个景点`
               } },
    grid: { left: 8, right: 40, top: 10, bottom: 10, containLabel: true },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: ordered.map((i) => i.name),
             axisLabel: { width: 84, overflow: 'truncate' } },
    series: [{
      type: 'bar',
      data: ordered.map((i) => ({
        value: i.value,
        itemStyle: {
          borderRadius: [0, 6, 6, 0],
          color: i.name === '其他城市' ? '#c0c4cc'
            : new echarts.graphic.LinearGradient(0, 0, 1, 0, [{ offset: 0, color: '#0d5fd8' }, { offset: 1, color: '#00b2a9' }]),
        },
      })),
      barWidth: 14,
      label: { show: true, position: 'right', formatter: '{c} 个' },
    }],
  })

  const radar = d.preferenceRadar || { categories: [], values: [] }
  render(radarRef.value, {
    tooltip: {},
    radar: { indicator: radar.categories.map((name) => ({ name })), radius: '62%' },
    series: [{ type: 'radar', data: [{ value: radar.values, name: '交互量', areaStyle: { opacity: 0.3 } }],
               itemStyle: { color: '#e6a23c' } }],
  })

  render(catRef.value, {
    tooltip: { trigger: 'item', formatter: '{b}: {c} 个 ({d}%)' },
    legend: { bottom: 0 },
    series: [{ type: 'pie', radius: '60%', center: ['50%', '45%'], data: d.categoryDist || [],
               label: { formatter: '{b} {d}%' } }],
  })

  const t = d.trend || { days: [], orders: [], behaviors: [] }
  render(trendRef.value, {
    tooltip: { trigger: 'axis' },
    legend: { data: ['订单量', '用户行为量'] },
    grid: { left: 8, right: 16, top: 40, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: t.days, boundaryGap: false },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { name: '订单量', type: 'line', data: t.orders, smooth: true,
        itemStyle: { color: '#409eff' }, areaStyle: { opacity: 0.15 } },
      { name: '用户行为量', type: 'line', data: t.behaviors, smooth: true,
        itemStyle: { color: '#67c23a' }, areaStyle: { opacity: 0.15 } },
    ],
  })
}

const load = async () => {
  loading.value = true
  try {
    const res = await request.get('/admin/stats/dashboard')
    data.value = res.data
    await nextTick()
    renderAll()
  } finally {
    loading.value = false
  }
}

const onResize = () => instances.forEach((c) => c.resize())

onMounted(() => {
  load()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  instances.forEach((c) => c.dispose())
})
</script>

<style scoped>
.stat-card {
  margin-bottom: 14px;
}
.stat-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
}
.stat-icon {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}
.stat-value {
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
}
.stat-label {
  font-size: 12px;
  color: #909399;
}
.chart {
  height: 300px;
}
.card-sub {
  font-size: 12px;
  color: #909399;
  font-weight: normal;
  margin-left: 4px;
}
.chart-wide {
  height: 280px;
}
.effect {
  padding: 18px 0 6px;
  text-align: center;
}
.effect-num {
  font-size: 34px;
  font-weight: 700;
}
.effect-label {
  color: #606266;
  font-size: 14px;
  margin-top: 4px;
}
.effect-sub {
  color: #c0c4cc;
  font-size: 12px;
  margin-top: 4px;
}
</style>
