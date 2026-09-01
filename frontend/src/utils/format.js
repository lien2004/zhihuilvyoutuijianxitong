/** tags 字段（JSON 数组字符串）与显示文本互转 */

export const parseTags = (str) => {
  try {
    return str ? JSON.parse(str) : []
  } catch {
    return []
  }
}

export const tagsText = (str) => parseTags(str).join(' / ')

/** 逗号分隔输入 -> JSON 数组字符串（空返回 null） */
export const tagsToJson = (text) => {
  const arr = (text || '').split(/[，,]/).map((s) => s.trim()).filter(Boolean)
  return arr.length ? JSON.stringify(arr) : null
}
