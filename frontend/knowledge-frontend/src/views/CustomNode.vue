<template>
  <div class="custom-node" :class="{ completed: data.completed }">
    <Handle type="target" :position="Position.Left" />

    <el-checkbox
      v-model="data.completed"
      @change="handleCheckboxChange"
      size="small"
    />
    <div v-if="isEditing" class="node-edit">
      <el-input
        v-model="editLabel"
        size="small"
        @blur="saveEdit"
        @keyup.enter="saveEdit"
        ref="inputRef"
        autofocus
      />
    </div>
    <span v-else @dblclick="startEdit" class="node-label">{{ data.label }}</span>

    <!-- 资源图标（当有 resources 时显示） -->
    <el-popover
      v-if="data.resources && data.resources.length > 0"
      placement="right"
      :width="300"
      trigger="click"
    >
      <template #reference>
        <el-icon class="resource-icon"><Collection /></el-icon>
      </template>
      <div class="resource-list">
        <h4>推荐资源</h4>
        <ul>
          <li v-for="(res, idx) in data.resources" :key="idx">
            <a :href="res.url" target="_blank">{{ res.title }} ({{ res.type }})</a>
          </li>
        </ul>
      </div>
    </el-popover>

    <Handle type="source" :position="Position.Right" />
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { ref, nextTick } from 'vue'
import { Handle, Position } from '@vue-flow/core'
import { Collection } from '@element-plus/icons-vue'

const props = defineProps<{
  id: string
  data: any
}>()

const isEditing = ref(false)
const editLabel = ref(props.data.label || '')
const inputRef = ref<HTMLInputElement>()


const startEdit = () => {
  editLabel.value = props.data.label
  isEditing.value = true
  nextTick(() => {
    inputRef.value?.focus()
  })
}

const saveEdit = async () => {
  if (!editLabel.value.trim()) {
    ElMessage.warning('节点名称不能为空')
    return
  }
  props.data.label = editLabel.value
  isEditing.value = false
}

const handleCheckboxChange = async (value: boolean) => {
  const roadmapId = props.data.roadmapId
  if (!roadmapId) {
    ElMessage.warning('未关联路线图，无法更新状态')
    return
  }
  try {
    await request.post(`/roadmaps/${roadmapId}/nodes/complete`, {
      nodeId: props.id,
      completed: value
    })
  } catch {
    ElMessage.error('更新节点状态失败')
    props.data.completed = !value
  }
}
</script>

<style scoped>
.handle {
  width: 16px !important;
  height: 16px !important;
  background-color: red !important;
  border: 2px solid white !important;
  border-radius: 50%;
  z-index: 100;
}

.node-label {
  cursor: pointer;
  user-select: none;
}
.node-edit {
  width: 100%;
}
.custom-node {
  position: relative;
  padding: 8px 12px;
  background: white;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  display: flex;
  align-items: center;
  gap: 8px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.1);
  min-width: 150px;
}
.custom-node.completed {
  background: #f0f9eb;
  border-color: #67c23a;
}
.resource-icon {
  cursor: pointer;
  font-size: 16px;
  color: #409eff;
  margin-left: auto;
}
.resource-list {
  max-height: 300px;
  overflow-y: auto;
}
.resource-list h4 {
  margin: 0 0 8px 0;
}
.resource-list ul {
  list-style: none;
  padding: 0;
  margin: 0;
}
.resource-list li {
  margin-bottom: 8px;
  font-size: 13px;
}
.resource-list a {
  color: #409eff;
  text-decoration: none;
}
.resource-list a:hover {
  text-decoration: underline;
}
</style>
