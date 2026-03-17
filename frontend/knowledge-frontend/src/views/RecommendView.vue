<template>
  <div class="recommend-container">
    <el-card>
      <template #header>
        <span>AI 智能学习路线推荐</span>
      </template>

      <!-- 输入表单 -->
      <el-form :model="form" label-width="100px" @submit.prevent="handleRecommend">
        <el-form-item label="学习目标">
          <el-input
            v-model="form.goal"
            placeholder="例如：学习 Spring Boot 从入门到项目实战"
            clearable
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleRecommend" :loading="loading">
            AI 生成路线
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 结果展示区域 -->
      <div v-if="result" class="result-area">
        <el-divider>生成的路线图</el-divider>

        <div class="save-actions" v-if="result">
          <el-button type="success" @click="saveAsRoadmap" :loading="savingRoadmap">
            保存为我的路线图并创建学习目标
          </el-button>
        </div>

        <!-- 可视化路线图 -->
        <div class="roadmap-preview">
          <VueFlow
            v-model="flowNodes"
            v-model:edges="flowEdges"
            :fit-view-on-init="true"
            :nodes-draggable="false"
            :nodes-connectable="false"
            class="vue-flow-basic"
          >
            <Background />
            <Controls />
          </VueFlow>
        </div>

        <!-- 详细资源列表 -->
        <div class="resource-list" v-for="(node, idx) in result.nodes" :key="idx">
          <h3>{{ node.title }}</h3>
          <p>{{ node.description }}</p>
          <ul>
            <li v-for="(res, ridx) in node.resources" :key="ridx">
              <a :href="res.url" target="_blank" rel="noopener">
                {{ res.title }} ({{ res.type }})
              </a>
            </li>
          </ul>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { VueFlow } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import { Controls } from '@vue-flow/controls'
import '@vue-flow/core/dist/style.css'
import '@vue-flow/core/dist/theme-default.css'

// 表单数据
const form = ref({ goal: '' })
const loading = ref(false)
const result = ref<any>(null)

// Vue Flow 数据
const flowNodes = ref<any[]>([])
const flowEdges = ref<any[]>([])

const savingRoadmap = ref(false)

const saveAsRoadmap = async () => {
  if (!result.value) return
  savingRoadmap.value = true
  try {
    // 1. 构造节点，将资源存入 data.resources
    const nodes = result.value.nodes.map((node: any, index: number) => {
      const id = `node-${Date.now()}-${index}` // 生成唯一ID
      return {
        id,
        type: 'custom', // 与路线图页面一致
        position: { x: 250, y: index * 120 + 50 }, // 简单垂直布局
        data: {
          label: node.title,
          description: node.description,
          completed: false,
          resources: node.resources, // 保存资源列表
        },
      }
    })

    // 2. 创建边（顺序连接）
    const edges = []
    for (let i = 0; i < nodes.length - 1; i++) {
      edges.push({
        id: `edge-${i}`,
        source: nodes[i].id,
        target: nodes[i + 1].id,
        type: 'smoothstep',
        animated: true,
      })
    }

    // 3. 构造 graphData JSON 字符串
    const graphData = JSON.stringify({ nodes, edges })

    // 4. 创建路线图
    const roadmapRes = await request.post('/roadmaps', {
      title: `AI生成：${form.value.goal}`,
      description: `基于目标“${form.value.goal}”自动生成的学习路线`,
      graphData: graphData,
    })

    const roadmapId = roadmapRes.data.id
    ElMessage.success('路线图保存成功！')

    // 5. 创建学习目标，关联该路线图
    await request.post('/goals', {
      title: form.value.goal,
      description: `自动生成的学习目标，关联AI路线图`,
      status: 'PLANNING',
      progress: 0,
      startDate: new Date().toISOString().split('T')[0], // 今日日期
      targetDate: '',
      roadmapId: roadmapId,
    })

    ElMessage.success('学习目标已创建！')
  } catch (error) {
    console.error(error)
    ElMessage.error('保存失败，请稍后重试')
  } finally {
    savingRoadmap.value = false
  }
}

// 调用 AI 推荐接口
const handleRecommend = async () => {
  if (!form.value.goal.trim()) {
    ElMessage.warning('请输入学习目标')
    return
  }
  loading.value = true
  try {
    const res = await request.post('/ai-recommend', { goal: form.value.goal })
    result.value = res.data

    // 将 AI 返回的节点转换为 Vue Flow 可渲染的节点
    // 简单布局：从上到下排列，每个节点水平居中，y 方向间隔 120px
    flowNodes.value = result.value.nodes.map((node: any, index: number) => ({
      id: `node-${index}`,
      type: 'default',
      position: { x: 250, y: index * 120 + 50 },
      data: { label: node.title }
    }))

    // 创建顺序连线
    flowEdges.value = []
    for (let i = 0; i < flowNodes.value.length - 1; i++) {
      flowEdges.value.push({
        id: `edge-${i}`,
        source: flowNodes.value[i].id,
        target: flowNodes.value[i + 1].id,
        type: 'smoothstep',
        animated: true,
      })
    }
  } catch (error) {
    console.error(error)
    ElMessage.error('生成失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.recommend-container {
  padding: 20px;
  max-width: 1000px;
  margin: 0 auto;
}

.roadmap-preview {
  width: 100%;
  height: 400px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  margin-bottom: 30px;
  background-color: #fafafa;
}

.result-area {
  margin-top: 30px;
}

.resource-list {
  margin-bottom: 25px;
  padding: 15px;
  background: #f9f9f9;
  border-radius: 8px;
  border-left: 4px solid #409eff;
}

.resource-list h3 {
  margin: 0 0 8px 0;
  color: #303133;
}

.resource-list p {
  margin: 0 0 12px 0;
  color: #606266;
  font-size: 14px;
}

.resource-list ul {
  list-style: none;
  padding: 0;
  margin: 0;
}

.resource-list li {
  margin-bottom: 6px;
  font-size: 14px;
}

.resource-list a {
  color: #409eff;
  text-decoration: none;
}

.resource-list a:hover {
  text-decoration: underline;
}

.save-actions {
  margin: 20px 0;
  text-align: right;
}

</style>
