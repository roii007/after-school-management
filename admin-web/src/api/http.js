const API_BASE = import.meta.env.VITE_API_BASE || ''
const SESSION_KEY = 'asc_session'

const ROLE_NAMES = {
  admin: '超级管理员',
  academic: '教务管理员',
  teacher: '教师',
  auditor: '审核员',
  parent: '家长'
}

const CATEGORY_TEXT = { tech: '科技素养', art: '艺术素养', sport: '体育健康', read: '阅读表达' }
const CATEGORY_CODE = { 科技素养: 'tech', 艺术素养: 'art', 体育健康: 'sport', 阅读表达: 'read' }

const POINT_TYPE_TEXT = {
  WORK_APPROVED: '作品审核通过',
  COMMENT_A: '教师点评 A 级',
  COMMENT_B: '教师点评 B 级',
  COMMENT_C: '教师点评 C 级',
  EXCHANGE: '积分兑换',
  MANUAL_ADD: '管理员加分',
  MANUAL_DEDUCT: '管理员扣分'
}
const POINT_TYPE_CODE = Object.keys(POINT_TYPE_TEXT).reduce((map, key) => {
  map[POINT_TYPE_TEXT[key]] = key
  return map
}, {})

const RULE_META = [
  { key: 'workApproved', event: 'WORK_APPROVED', name: '作品审核通过', period: '每次', remark: '经审核通过的作品奖励' },
  { key: 'commentA', event: 'COMMENT_A', name: '教师点评 A 级', period: '每次', remark: '获得 A 级点评奖励' },
  { key: 'commentB', event: 'COMMENT_B', name: '教师点评 B 级', period: '每次', remark: '获得 B 级点评奖励' },
  { key: 'commentC', event: 'COMMENT_C', name: '教师点评 C 级', period: '每次', remark: '获得 C 级点评奖励' }
]

function has(value) {
  return value !== undefined && value !== null && value !== ''
}

function toNumber(value) {
  return has(value) ? Number(value) : undefined
}

function getSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null')
  } catch (e) {
    return null
  }
}

function setSession(session) {
  localStorage.setItem(SESSION_KEY, JSON.stringify(session))
}

function clearSession() {
  localStorage.removeItem(SESSION_KEY)
}

function queryString(query) {
  if (!query) return ''
  const params = new URLSearchParams()
  Object.keys(query).forEach((key) => {
    const value = query[key]
    if (has(value)) params.append(key, value)
  })
  const str = params.toString()
  return str ? '?' + str : ''
}

async function request(method, path, body, query) {
  const url = API_BASE + path + queryString(query)
  const headers = {}
  const session = getSession()
  if (session && session.token) {
    headers.Authorization = 'Bearer ' + session.token
  }
  const options = { method, headers }
  if (body instanceof FormData) {
    options.body = body
  } else if (body !== undefined && body !== null) {
    headers['Content-Type'] = 'application/json'
    options.body = JSON.stringify(body)
  }
  const res = await fetch(url, options)
  let payload = null
  try {
    payload = await res.json()
  } catch (e) {
    payload = null
  }
  if (res.status === 401) {
    if (path === '/api/auth/login') {
      throw new Error((payload && payload.message) || '用户名或密码错误')
    }
    clearSession()
    if (window.location.hash !== '#/login') {
      window.location.hash = '#/login'
    }
    throw new Error((payload && payload.message) || '登录已过期，请重新登录')
  }
  if (!res.ok) {
    throw new Error((payload && payload.message) || '请求失败（' + res.status + '）')
  }
  // 后端异常统一返回 HTTP 200 + 业务码，这里单独识别登录失效
  if (payload && payload.code === 401) {
    clearSession()
    if (window.location.hash !== '#/login') {
      window.location.hash = '#/login'
    }
    throw new Error(payload.message || '登录已过期，请重新登录')
  }
  if (payload && payload.code !== undefined && payload.code !== 0) {
    throw new Error(payload.message || '请求失败')
  }
  return payload ? payload.data : null
}

const get = (path, query) => request('GET', path, null, query)
const post = (path, body, query) => request('POST', path, body, query)
const put = (path, body, query) => request('PUT', path, body, query)
const del = (path, query) => request('DELETE', path, null, query)

function pageQuery(params = {}) {
  const query = {
    page: params.page || 1,
    size: params.pageSize || params.size || 10,
    keyword: params.keyword
  }
  return query
}

function pageResult(data, mapper) {
  const records = (data && data.records) || []
  return {
    total: (data && data.total) || 0,
    list: mapper ? records.map(mapper) : records
  }
}

function bindStatusText(value) {
  return Number(value) === 1 ? '已绑定' : '未绑定'
}

function workStatusText(value) {
  const map = { 0: 'pending', 1: 'approved', 2: 'rejected' }
  return map[value] || 'pending'
}

function workStatusValue(value) {
  const map = { pending: 0, approved: 1, rejected: 2 }
  return has(value) ? map[value] : undefined
}

function orderStatusText(value) {
  const map = { 0: 'pending', 1: 'approved', 2: 'delivered', 3: 'rejected' }
  return map[value] || 'pending'
}

function orderStatusValue(value) {
  const map = { pending: 0, approved: 1, delivered: 2, rejected: 3 }
  return has(value) ? map[value] : undefined
}

function courseStatusText(value) {
  return Number(value) === 1 ? '开课中' : '已结课'
}

function courseStatusValue(value) {
  if (!has(value)) return undefined
  if (value === '开课中') return 1
  if (value === '已结课') return 2
  const num = Number(value)
  return Number.isNaN(num) ? undefined : num
}

function categoryText(value) {
  return CATEGORY_TEXT[value] || value || ''
}

function mapStudent(row) {
  return {
    id: row.id,
    no: row.studentNo,
    name: row.studentName,
    gender: row.gender,
    classId: row.classId,
    className: row.className,
    schoolId: row.schoolId,
    schoolName: row.schoolName,
    guardian: row.guardian,
    phone: row.guardianPhone || row.phone,
    bindStatus: bindStatusText(row.bindStatus),
    points: row.points || 0,
    status: row.status,
    createdAt: row.createTime
  }
}

function mapClass(row) {
  return {
    id: row.id,
    name: row.className,
    grade: row.grade,
    schoolId: row.schoolId,
    schoolName: row.schoolName,
    headTeacherId: row.headTeacherId,
    headTeacherName: row.headTeacherName,
    room: row.room,
    studentCount: row.studentCount || 0,
    courseCount: row.courseCount || 0,
    status: row.status,
    createdAt: row.createTime
  }
}

function mapTeacher(row) {
  return {
    id: row.id,
    name: row.realName || row.name,
    username: row.username,
    gender: row.gender || '',
    subject: row.subject || '',
    title: row.title || '教师',
    phone: row.phone,
    avatar: row.avatar,
    courseIds: [],
    courseNames: row.courseNames || (row.courses || []).join('、'),
    courseCount: row.courseCount || 0,
    classCount: row.classCount || 0,
    status: row.status
  }
}

function mapCourse(row) {
  return {
    id: row.id,
    code: row.courseCode,
    name: row.courseName,
    category: categoryText(row.category),
    teacherId: row.teacherId,
    teacherName: row.teacherName,
    totalLesson: row.totalLesson,
    classIds: row.classIds || [],
    classNames: row.classNames || '',
    studentCount: row.studentCount || 0,
    workCount: row.workCount || 0,
    approvedCount: row.approvedCount || 0,
    finishedLesson: row.finishedLesson || 0,
    status: courseStatusText(row.status),
    term: row.term,
    intro: row.intro,
    cover: row.cover
  }
}

function mapLesson(row) {
  return {
    id: row.id,
    courseId: row.courseId,
    classId: row.classId,
    courseName: row.courseName,
    className: row.className,
    lessonNo: row.lessonNo,
    title: row.title,
    planDate: row.planDate,
    duration: row.duration,
    objective: row.objective,
    status: Number(row.status) === 1 ? '已完成' : '未开始'
  }
}

function mapComment(row) {
  return {
    id: row.id,
    workId: row.workId,
    workTitle: row.workTitle,
    workCover: row.workCover,
    studentId: row.studentId,
    studentName: row.studentName,
    teacherId: row.teacherId,
    teacherName: row.teacherName,
    level: row.level,
    content: row.content,
    score: row.score,
    createdAt: row.createdAt || row.createTime,
    levelText: { A: 'A · 优秀', B: 'B · 良好', C: 'C · 合格' }[row.level]
  }
}

function mapWork(row) {
  return {
    id: row.id,
    studentId: row.studentId,
    studentNo: row.studentNo,
    studentName: row.studentName,
    classId: row.classId,
    className: row.className,
    courseId: row.courseId,
    courseName: row.courseName,
    lessonId: row.lessonId,
    title: row.title,
    type: Number(row.workType) === 2 ? 'video' : 'image',
    cover: row.cover,
    desc: row.description,
    submitAt: row.submitTime,
    status: workStatusText(row.status),
    score: row.score,
    points: row.points,
    auditRemark: row.auditRemark,
    auditedBy: row.auditedBy,
    auditedAt: row.auditedAt,
    likeCount: row.likeCount || 0,
    commentCount: row.commentCount || (row.comments ? row.comments.length : 0),
    comments: (row.comments || []).map(mapComment)
  }
}

function mapPointLog(row) {
  return {
    id: row.id,
    studentId: row.studentId,
    studentName: row.studentName,
    change: row.change,
    balance: row.balance,
    type: POINT_TYPE_TEXT[row.bizType] || row.bizType,
    reason: row.reason,
    operator: row.operator,
    createdAt: row.createdAt || row.createTime
  }
}

function mapOrder(row) {
  return {
    id: row.id,
    orderNo: row.orderNo,
    studentId: row.studentId,
    studentName: row.studentName,
    prizeId: row.prizeId,
    prizeName: row.prizeName,
    points: row.points,
    pickupId: row.pickupId,
    pickupName: row.pickupName,
    status: orderStatusText(row.status),
    statusText: { pending: '待审核', approved: '待领取', delivered: '已领取', rejected: '已驳回' }[orderStatusText(row.status)],
    remark: row.remark,
    createdAt: row.createdAt || row.createTime,
    handledAt: row.handledAt
  }
}

function mapPrize(row) {
  return {
    id: row.id,
    name: row.prizeName,
    image: row.image,
    points: row.points,
    stock: row.stock,
    sold: row.sold || 0,
    status: row.status
  }
}

/* ------------------------------ 认证 ------------------------------ */
export async function login({ username, password }) {
  const data = await post('/api/auth/login', { username, password, device: 'web' })
  const user = data.user || {}
  const roles = user.roles || []
  const roleCode = roles.includes('admin') ? 'admin' : (roles[0] || '')
  const session = {
    userId: user.id,
    username: user.username,
    name: user.realName,
    roleCode,
    roleName: ROLE_NAMES[roleCode] || roleCode,
    schoolId: user.schoolId,
    teacherId: user.id,
    dataScope: user.dataScope,
    roles,
    perms: user.perms || [],
    token: data.token
  }
  setSession(session)
  return session
}

export async function logout() {
  try {
    await post('/api/auth/logout')
  } catch (e) {
    // 忽略退出接口异常，保证本地登录态一定被清理
  }
  clearSession()
  return true
}

export { getSession }

/* ------------------------------ 工作台 ------------------------------ */
export async function getDashboard() {
  const [overview, trend, works, comments, rank] = await Promise.all([
    get('/api/stats/overview'),
    get('/api/stats/trend', { days: 7 }),
    get('/api/works', { page: 1, size: 4, status: 0 }),
    get('/api/comments', { page: 1, size: 4 }),
    get('/api/points/rank', { limit: 5 })
  ])
  const recentComments = ((comments && comments.records) || []).map(mapComment)
  return {
    studentCount: overview.studentCount,
    teacherCount: overview.teacherCount,
    courseCount: overview.courseCount,
    classCount: overview.classCount,
    workCount: overview.workCount,
    pendingCount: overview.pendingWorkCount,
    approvedRate: Math.round(overview.approvedRate || 0),
    totalPoints: overview.totalPoints,
    exchangeCount: overview.orderCount,
    trend: (trend || []).map((item) => ({
      label: (item.date || '').slice(5),
      submitted: item.works,
      approved: item.approved
    })),
    pendingList: ((works && works.records) || []).map((row) => ({
      id: row.id,
      title: row.title,
      studentName: row.studentName,
      courseName: row.courseName,
      submitAt: row.submitTime,
      cover: row.cover,
      type: Number(row.workType) === 2 ? 'video' : 'image'
    })),
    latestComments: recentComments.map((item) => ({ ...item, cover: item.workCover })),
    ranking: (rank || []).map((item, index) => ({
      rank: index + 1,
      name: item.studentName,
      className: item.className || '',
      points: item.points
    }))
  }
}

/* ------------------------------ 学籍 ------------------------------ */
export async function listStudents(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/students', {
    ...pageQuery(params),
    classId: toNumber(filters.classId)
  })
  return pageResult(data, mapStudent)
}

export async function saveStudent(payload) {
  const body = {
    studentNo: payload.no || '2024' + String(Date.now()).slice(-6),
    studentName: payload.name,
    gender: payload.gender,
    classId: toNumber(payload.classId),
    guardian: payload.guardian,
    guardianPhone: payload.phone,
    status: payload.status === undefined ? 1 : Number(payload.status)
  }
  if (payload.id) {
    await put('/api/students/' + payload.id, body)
  } else {
    await post('/api/students', body)
  }
  return true
}

export async function deleteStudent(id) {
  await del('/api/students/' + id)
  return true
}

export async function importStudents(rows) {
  const classes = await get('/api/classes/all')
  const classMap = {}
  ;(classes || []).forEach((item) => {
    classMap[item.className] = item.id
  })
  let success = 0
  let failed = 0
  for (let i = 0; i < rows.length; i++) {
    const row = rows[i]
    const classId = classMap[row.className]
    if (!row.name || !classId) {
      failed++
      continue
    }
    try {
      await post('/api/students', {
        studentNo: row.no || '2024' + String(Date.now()).slice(-6) + i,
        studentName: row.name,
        gender: row.gender || '男',
        classId,
        guardian: row.guardian || '',
        guardianPhone: row.phone || '',
        status: 1
      })
      success++
    } catch (e) {
      failed++
    }
  }
  return { success, failed }
}

export async function transferStudents(ids, classId) {
  for (const id of ids) {
    await post('/api/students/transfer', {
      studentId: id,
      classId: toNumber(classId),
      reason: '批量调班'
    })
  }
  return true
}

export async function listClasses(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/classes', {
    ...pageQuery(params),
    schoolId: toNumber(filters.schoolId)
  })
  return pageResult(data, mapClass)
}

export async function saveClass(payload) {
  const body = {
    className: payload.name,
    grade: payload.grade,
    schoolId: toNumber(payload.schoolId) || 1,
    headTeacherId: toNumber(payload.headTeacherId),
    room: payload.room,
    status: payload.status === undefined ? 1 : Number(payload.status)
  }
  if (payload.id) {
    await put('/api/classes/' + payload.id, body)
  } else {
    await post('/api/classes', body)
  }
  return true
}

export async function deleteClass(id) {
  await del('/api/classes/' + id)
  return true
}

/* ------------------------------ 教务 ------------------------------ */
export async function listTeachers(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/teachers', {
    ...pageQuery(params),
    status: toNumber(filters.status),
    subject: filters.subject
  })
  return pageResult(data, mapTeacher)
}

export async function saveTeacher(payload) {
  const body = {
    name: payload.name,
    gender: payload.gender,
    subject: payload.subject,
    title: payload.title,
    phone: payload.phone,
    username: payload.username || ('teacher' + String(Date.now()).slice(-6)),
    status: payload.status === undefined ? 1 : Number(payload.status)
  }
  if (payload.id) {
    await put('/api/teachers/' + payload.id, body)
  } else {
    await post('/api/teachers', body)
  }
  return true
}

export async function deleteTeacher(id) {
  await del('/api/teachers/' + id)
  return true
}

export async function listCourses(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/courses', {
    ...pageQuery(params),
    category: CATEGORY_CODE[filters.category] || filters.category,
    teacherId: toNumber(filters.teacherId),
    status: courseStatusValue(filters.status)
  })
  return pageResult(data, mapCourse)
}

export async function saveCourse(payload) {
  const body = {
    courseName: payload.name,
    courseCode: payload.code,
    category: CATEGORY_CODE[payload.category] || payload.category,
    teacherId: toNumber(payload.teacherId),
    totalLesson: toNumber(payload.totalLesson),
    term: payload.term,
    intro: payload.intro,
    cover: payload.cover,
    status: courseStatusValue(payload.status)
  }
  let courseId = payload.id
  if (courseId) {
    await put('/api/courses/' + courseId, body)
  } else {
    const created = await post('/api/courses', body)
    courseId = created && created.id
  }
  if (courseId && Array.isArray(payload.classIds)) {
    const existing = await get('/api/courses/' + courseId + '/classes')
    const desired = payload.classIds.map(Number)
    const existingClassIds = (existing || []).map((item) => Number(item.classId))
    for (const item of existing || []) {
      if (!desired.includes(Number(item.classId))) {
        await del('/api/course-classes/' + item.id)
      }
    }
    for (const classId of desired) {
      if (!existingClassIds.includes(classId)) {
        await post('/api/courses/' + courseId + '/classes', {
          classId,
          teacherId: toNumber(payload.teacherId)
        })
      }
    }
  }
  return true
}

export async function deleteCourse(id) {
  await del('/api/courses/' + id)
  return true
}

export async function listCourseClasses(courseId) {
  const rows = await get('/api/courses/' + courseId + '/classes')
  return (rows || []).map((row) => ({
    id: row.id,
    courseId: row.courseId,
    classId: row.classId,
    courseName: row.courseName,
    className: row.className,
    teacherId: row.teacherId,
    teacherName: row.teacherName,
    lessonTotal: row.lessonTotal,
    finished: row.finished,
    weekday: row.weekday,
    timeRange: row.timeRange,
    startDate: row.startDate,
    endDate: row.endDate,
    status: row.status,
    studentCount: row.studentCount || 0
  }))
}

export async function listLessons({ courseId, classId } = {}) {
  const rows = await get('/api/lessons', { courseId, classId })
  return (rows || []).map(mapLesson)
}

export async function saveLesson(payload) {
  if (!payload.id) return true
  if (payload.status === '已完成') {
    await put('/api/lessons/' + payload.id + '/finish')
  } else if (payload.status) {
    await put('/api/lessons/' + payload.id, { status: 0 })
  }
  return true
}

/* ------------------------------ 内容 ------------------------------ */
export async function listWorks(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/works', {
    ...pageQuery(params),
    status: workStatusValue(filters.status),
    courseId: toNumber(filters.courseId)
  })
  return pageResult(data, mapWork)
}

export async function getWork(id) {
  const data = await get('/api/works/' + id)
  return mapWork(data)
}

export async function auditWork({ id, pass, remark, level }) {
  await post('/api/works/' + id + '/audit', {
    result: pass ? 1 : 2,
    remark,
    level
  })
  return true
}

export async function listComments(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/comments', {
    ...pageQuery(params),
    level: filters.level
  })
  return pageResult(data, mapComment)
}

export async function createComment({ workId, content, level, score }) {
  await post('/api/comments', {
    workId: toNumber(workId),
    content,
    level,
    score: toNumber(score)
  })
  return true
}

export async function deleteComment(id) {
  await del('/api/comments/' + id)
  return true
}

export async function listTemplates() {
  const rows = await get('/api/comment-templates')
  return (rows || []).map((row) => ({
    id: row.id,
    name: row.templateName,
    level: row.level,
    levelText: { A: 'A · 优秀', B: 'B · 良好', C: 'C · 合格' }[row.level],
    courseCategory: row.courseCategory,
    content: row.content,
    useCount: row.useCount || 0
  }))
}

export async function saveTemplate(payload) {
  const body = {
    templateName: payload.name,
    level: payload.level,
    courseCategory: payload.courseCategory,
    content: payload.content
  }
  if (payload.id) {
    await put('/api/comment-templates/' + payload.id, body)
  } else {
    await post('/api/comment-templates', body)
  }
  return true
}

export async function deleteTemplate(id) {
  await del('/api/comment-templates/' + id)
  return true
}

/* ------------------------------ 激励 ------------------------------ */
export async function listPointRules() {
  const data = await get('/api/points/rules')
  return RULE_META.map((item, index) => ({
    id: index + 1,
    event: item.event,
    name: item.name,
    period: item.period,
    remark: item.remark,
    points: data[item.key] || 0,
    enabled: 1
  }))
}

export async function savePointRule(payload) {
  const meta = RULE_META.find((item) => item.event === payload.event) || RULE_META[payload.id - 1]
  if (!meta) {
    throw new Error('后端仅支持固定的四类积分规则')
  }
  const current = await get('/api/points/rules')
  current[meta.key] = Number(payload.points) || 0
  await put('/api/points/rules', current)
  return true
}

export async function listPointLogs(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/points/logs', {
    ...pageQuery(params),
    bizType: POINT_TYPE_CODE[filters.type] || filters.type
  })
  return pageResult(data, mapPointLog)
}

export async function listPrizes(params = {}) {
  const data = await get('/api/prizes', pageQuery(params))
  return pageResult(data, mapPrize)
}

export async function savePrize(payload) {
  const body = {
    prizeName: payload.name,
    image: payload.image,
    points: toNumber(payload.points),
    stock: toNumber(payload.stock),
    status: payload.status === undefined ? 1 : toNumber(payload.status)
  }
  if (payload.id) {
    await put('/api/prizes/' + payload.id, body)
  } else {
    await post('/api/prizes', body)
  }
  return true
}

export async function listOrders(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/exchange-orders', {
    ...pageQuery(params),
    status: orderStatusValue(filters.status)
  })
  return pageResult(data, mapOrder)
}

export async function handleOrder({ id, pass, remark }) {
  await put('/api/exchange-orders/' + id + '/handle', {
    status: pass ? 1 : 3,
    remark
  })
  return true
}

export async function deliverOrder(id) {
  await put('/api/exchange-orders/' + id + '/deliver')
  return true
}

export async function listPickup() {
  const rows = await get('/api/pickup-locations')
  return (rows || []).map((row) => ({
    id: row.id,
    name: row.locationName,
    address: row.address,
    contact: row.contact,
    phone: row.phone,
    status: row.status
  }))
}

export async function savePickup(payload) {
  const body = {
    locationName: payload.name,
    address: payload.address,
    contact: payload.contact,
    phone: payload.phone,
    status: payload.status === undefined ? 1 : toNumber(payload.status)
  }
  if (payload.id) {
    await put('/api/pickup-locations/' + payload.id, body)
  } else {
    await post('/api/pickup-locations', body)
  }
  return true
}

/* ------------------------------ 统计 ------------------------------ */
export async function getCourseDistribution() {
  const rows = await get('/api/stats/course-distribution')
  return (rows || []).map((row) => ({
    name: row.courseName,
    value: row.workCount,
    approved: row.approvedCount
  }))
}

export async function getClassActivity() {
  const rows = await get('/api/stats/class-activity')
  return (rows || []).map((row) => ({
    name: row.className,
    studentCount: row.studentCount,
    workCount: row.workCount,
    activeRate: row.activeRate,
    commentCount: row.commentCount
  }))
}

export async function getTeacherWorkload() {
  const rows = await get('/api/stats/teacher-workload')
  return (rows || []).map((row) => ({
    name: row.teacherName,
    subject: row.subject,
    courseCount: row.courseCount,
    classCount: row.classCount,
    lessonCount: row.lessonCount,
    auditCount: row.auditCount,
    commentCount: row.commentCount
  }))
}

export async function getStatsSummary() {
  const data = await get('/api/stats/overview')
  return {
    totalWorks: data.workCount,
    approved: data.approvedWorkCount,
    pending: data.pendingWorkCount,
    rejected: data.rejectedWorkCount,
    totalComments: data.commentCount,
    avgScore: data.avgScore,
    totalPoints: data.totalPoints,
    exchangePoints: data.exchangePoints,
    weekWorks: data.weekWorks
  }
}

/* ------------------------------ 系统 ------------------------------ */
export async function listUsers(params = {}) {
  const filters = params.filters || {}
  const data = await get('/api/system/users', {
    ...pageQuery(params),
    status: toNumber(filters.status)
  })
  return pageResult(data, (row) => ({
    id: row.id,
    username: row.username,
    name: row.realName,
    phone: row.phone,
    roleCode: (row.roleCodes || [])[0],
    roleName: (row.roleNames || [])[0],
    schoolId: row.schoolId,
    schoolName: row.schoolName,
    status: row.status,
    lastLogin: row.lastLoginAt,
    createdAt: row.createTime
  }))
}

export async function saveUser(payload) {
  if (payload.id && !payload.username && !payload.roleCode) {
    await put('/api/system/users/' + payload.id + '/status', { status: payload.status })
    return true
  }
  const roles = await get('/api/system/roles')
  const role = (roles || []).find((item) => item.roleCode === payload.roleCode) || {}
  const body = {
    username: payload.username,
    realName: payload.name,
    phone: payload.phone,
    schoolId: toNumber(payload.schoolId),
    status: payload.status === undefined ? 1 : toNumber(payload.status),
    roleIds: role.id ? [role.id] : []
  }
  if (payload.id) {
    await put('/api/system/users/' + payload.id, body)
  } else {
    await post('/api/system/users', body)
  }
  return true
}

export async function deleteUser(id) {
  await del('/api/system/users/' + id)
  return true
}

export async function listRoles() {
  const rows = await get('/api/system/roles')
  return (rows || []).map((row) => ({
    id: row.id,
    name: row.roleName,
    code: row.roleCode,
    description: row.description,
    dataScope: row.dataScope,
    status: row.status,
    userCount: row.userCount || 0,
    permIds: row.permissionIds || []
  }))
}

export async function saveRole(payload) {
  const body = {
    roleName: payload.name,
    roleCode: payload.code,
    description: payload.description,
    dataScope: toNumber(payload.dataScope) || 1,
    status: payload.status === undefined ? 1 : toNumber(payload.status),
    permissionIds: payload.permIds || []
  }
  if (payload.id) {
    await put('/api/system/roles/' + payload.id, body)
  } else {
    await post('/api/system/roles', body)
  }
  return true
}

export async function getPermTree() {
  const rows = await get('/api/system/permissions/tree')
  const mapNode = (row) => ({
    id: row.id,
    name: row.permName,
    code: row.permCode,
    parentId: row.parentId,
    children: (row.children || []).map(mapNode)
  })
  return (rows || []).map(mapNode)
}

export async function listDicts() {
  const rows = await get('/api/system/dicts')
  const list = await Promise.all((rows || []).map(async (row) => {
    const items = await get('/api/system/dicts/' + row.id + '/items')
    return {
      id: row.id,
      name: row.dictName,
      code: row.dictCode,
      status: row.status,
      items: (items || []).map((item) => ({
        id: item.id,
        label: item.itemLabel,
        value: item.itemValue,
        sort: item.sort,
        status: item.status
      }))
    }
  }))
  return list
}

export async function saveDict(payload) {
  const body = {
    dictName: payload.name,
    dictCode: payload.code,
    status: payload.status === undefined ? 1 : toNumber(payload.status)
  }
  let dictId = payload.id
  if (dictId) {
    await put('/api/system/dicts/' + dictId, body)
  } else {
    const created = await post('/api/system/dicts', body)
    dictId = created && created.id
  }
  if (dictId && Array.isArray(payload.items)) {
    const existing = await get('/api/system/dicts/' + dictId + '/items')
    for (const item of existing || []) {
      await del('/api/system/dict-items/' + item.id)
    }
    for (const item of payload.items) {
      await post('/api/system/dict-items', {
        dictId,
        itemLabel: item.label,
        itemValue: item.value,
        sort: item.sort || 0,
        status: item.status === undefined ? 1 : toNumber(item.status)
      })
    }
  }
  return true
}

export async function deleteDict(id) {
  await del('/api/system/dicts/' + id)
  return true
}

export async function listOpLogs(params = {}) {
  const data = await get('/api/system/logs/operation', pageQuery(params))
  return pageResult(data, (row) => ({
    id: row.id,
    username: row.username,
    module: row.module,
    action: row.action,
    uri: row.uri,
    ip: row.ip,
    cost: row.costMs,
    createdAt: row.createTime
  }))
}

export async function listLoginLogs(params = {}) {
  const data = await get('/api/system/logs/login', pageQuery(params))
  return pageResult(data, (row) => ({
    id: row.id,
    username: row.username,
    ip: row.ip,
    device: row.device,
    location: row.location,
    status: row.status,
    message: row.message,
    createdAt: row.createTime
  }))
}

export async function listBindLogs(params = {}) {
  const data = await get('/api/system/logs/bind', pageQuery(params))
  return pageResult(data, (row) => ({
    id: row.id,
    studentId: row.studentId,
    studentName: row.studentName,
    studentNo: row.studentNo,
    guardian: row.guardian,
    phone: row.phone,
    status: row.status === 1 ? '成功' : row.status,
    createdAt: row.createTime
  }))
}

export function resetDemoData() {
  return Promise.reject(new Error('演示数据重置仅在 Mock 模式可用'))
}

/* ------------------------------ 小程序 / H5 ------------------------------ */
export async function getTeacherHome(teacherId) {
  const [home, coursePage, workPage] = await Promise.all([
    get('/api/mobile/teacher/home'),
    get('/api/courses', { page: 1, size: 100 }),
    get('/api/works', { page: 1, size: 1 })
  ])
  const courses = ((coursePage && coursePage.records) || []).map(mapCourse)
  let classes = (home.classes || []).map((item) => ({
    id: item.classId,
    name: item.className,
    grade: item.grade,
    room: item.room,
    studentCount: item.studentCount || 0,
    courseNames: (item.courses || []).join('、')
  }))
  const session = getSession()
  if (!classes.length && session && session.roleCode !== 'teacher') {
    const classPage = await get('/api/classes', { page: 1, size: 100 })
    classes = ((classPage && classPage.records) || []).map((row) => ({
      id: row.id,
      name: row.className,
      grade: row.grade,
      room: row.room,
      studentCount: row.studentCount || 0,
      courseNames: ''
    }))
  }
  const teacher = {
    id: teacherId,
    name: home.teacherName,
    gender: '',
    subject: courses.length ? courses[0].category : '',
    title: '教师',
    phone: '',
    status: 1
  }
  return {
    teacher,
    stats: {
      classCount: home.classCount || 0,
      studentCount: classes.reduce((sum, item) => sum + item.studentCount, 0),
      pending: home.pendingCount || 0,
      works: (workPage && workPage.total) || 0
    },
    classes,
    courses: courses.map((item) => ({
      ...item,
      finished: item.finishedLesson,
      classIds: item.classIds
    })),
    pendingWorks: (home.pendingWorks || []).map(mapWork)
  }
}

export async function getTeacherWorks(teacherId) {
  const data = await get('/api/works', { page: 1, size: 200 })
  return pageResult(data, mapWork).list
}

export async function submitWork({ studentId, courseId, title, type, desc, cover }) {
  const data = await post('/api/mobile/works', {
    studentId: toNumber(studentId),
    courseId: toNumber(courseId),
    title,
    workType: type === 'video' ? 2 : 1,
    description: desc || '',
    cover: cover || ''
  })
  return mapWork(data) || {
    studentId: toNumber(studentId),
    courseId: toNumber(courseId),
    title,
    type: type || 'image',
    desc: desc || '',
    cover: cover || '',
    status: 'pending'
  }
}

export async function getParentHome(studentNo) {
  const home = await get('/api/mobile/parent/home')
  const child = (home.children || []).find((item) => item.studentNo === studentNo)
  if (!child) {
    // 未绑定时返回 null，页面展示绑定表单而不是抛出未捕获异常
    return null
  }
  const [workPage, points, prizePage] = await Promise.all([
    get('/api/mobile/parent/works', { studentId: child.studentId, page: 1, size: 200 }),
    get('/api/mobile/parent/points', { studentId: child.studentId }),
    get('/api/prizes', { page: 1, size: 100 })
  ])
  const works = pageResult(workPage, mapWork).list
  const account = points.account || {}
  const student = {
    id: child.studentId,
    no: child.studentNo,
    name: child.studentName,
    className: child.className,
    schoolName: child.schoolName,
    grade: child.grade,
    points: account.balance === undefined ? child.points : account.balance,
    bindStatus: '已绑定'
  }
  const logs = (points.logs || []).map(mapPointLog)
  const orders = (points.orders || []).map(mapOrder)
  const courses = (child.courses || []).map((item) => ({
    id: item.id,
    name: item.courseName,
    cover: item.cover,
    category: categoryText(item.category),
    intro: item.intro,
    totalLesson: item.totalLesson,
    finished: item.finishedLesson || 0,
    classNames: child.className,
    status: '开课中'
  }))
  const prizes = ((prizePage && prizePage.records) || []).map(mapPrize).filter((item) => Number(item.status) === 1)
  return {
    student,
    works,
    logs,
    orders,
    courses,
    prizes,
    stats: {
      works: works.length,
      approved: works.filter((item) => item.status === 'approved').length,
      comments: works.reduce((sum, item) => sum + item.comments.length, 0)
    }
  }
}

export async function redeem({ studentId, prizeId, pickupId }) {
  const data = await post('/api/exchange', {
    studentId: toNumber(studentId),
    prizeId: toNumber(prizeId),
    pickupId: toNumber(pickupId)
  })
  return data || {}
}

export async function parentBind({ studentNo, studentName, phone }) {
  return post('/api/mobile/bind', {
    studentNo,
    guardianPhone: phone
  })
}

export async function getClassesOptions() {
  const rows = await get('/api/classes/all')
  return (rows || []).map((row) => ({
    label: row.className,
    value: row.id,
    schoolId: row.schoolId
  }))
}
